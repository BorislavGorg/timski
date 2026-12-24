package mk.znajko.seed;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import mk.znajko.model.*;
import jakarta.persistence.EntityManager;
import mk.znajko.repository.AppUserRepository;
import mk.znajko.repository.LevelRepository;
import mk.znajko.repository.QuestionRepository;
import mk.znajko.repository.TopicRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * При секое стартување ја усогласува базата со seed фајловите во src/main/resources/seed:
 * <ul>
 *   <li>catalog.json – курсеви, нивните квизови и нивоата на секој квиз</li>
 *   <li>questions/{курс}/{квиз}-{ниво}.json – банката прашања на секое ниво (со превод во полето en)</li>
 *   <li>categories-en.json – англиски имиња на категориите</li>
 * </ul>
 * Прашањата се препознаваат по текстот, па повторното стартување не создава дупликати:
 * ново прашање се додава, постоечкото се ажурира (и се преместува ако е во друго ниво),
 * а прашање што повеќе го нема во фајловите станува неактивно. Ништо не се брише, за
 * старите обиди и резултати да останат читливи.
 * <p>
 * Сè е во една трансакција: новите квизови стануваат видливи одеднаш, со целосните банки прашања.
 * Прашањата се обработуваат ниво по ниво, за во меморија никогаш да не е целата содржина.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    /** Формат на едно прашање во JSON: точниот одговор е посебно, а 3 погрешни во листа. */
    record SeedQuestion(String category, String question, String answer, List<String> wrong, String explanation,
                        Translation en) {
    }

    /** Англискиот превод на прашањето; погрешните одговори се по ист редослед како на македонски. */
    record Translation(String question, String answer, List<String> wrong, String explanation) {
    }

    static final String CATEGORIES_EN = "seed/categories-en.json";

    /** Одговор на двата јазика. */
    private record OptionText(String mk, String en) {
    }

    private final ObjectMapper objectMapper;
    private final TopicRepository topicRepository;
    private final LevelRepository levelRepository;
    private final EntityManager entityManager;
    private final QuestionRepository questionRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public DataSeeder(ObjectMapper objectMapper, TopicRepository topicRepository,
                      LevelRepository levelRepository, EntityManager entityManager,
                      QuestionRepository questionRepository, AppUserRepository userRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.admin.username}") String adminUsername,
                      @Value("${app.admin.password}") String adminPassword) {
        this.objectMapper = objectMapper;
        this.topicRepository = topicRepository;
        this.levelRepository = levelRepository;
        this.entityManager = entityManager;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        createAdmin();
        SeedCatalog planned = SeedCatalog.load(objectMapper);
        SeedCatalog catalog = planned.published();
        if (catalog.quizCount() < planned.quizCount()) {
            log.info("Seed: {} од {} квизови во каталогот се комплетни и објавени",
                    catalog.quizCount(), planned.quizCount());
        }

        Sync sync = new Sync(loadCategories(objectMapper));
        for (Object[] row : questionRepository.findIndexForSeeding()) {
            Existing existing = new Existing((Long) row[0], (Long) row[2], (Boolean) row[3]);
            sync.all.add(existing);
            sync.byText.putIfAbsent(key((String) row[1]), existing);
        }

        for (SeedLevelFile file : syncCatalog(catalog)) {
            syncLevel(file, sync);
            entityManager.flush();
            entityManager.clear();
        }

        // прашања што ги нема во seed фајловите на нивото: остануваат за историјата, но не се играат
        List<Long> retired = sync.all.stream()
                .filter(q -> q.active() && !sync.seen.contains(q.id()) && sync.seededLevels.contains(q.levelId()))
                .map(Existing::id)
                .toList();
        if (!retired.isEmpty()) {
            questionRepository.deactivate(retired);
        }
        log.info("Seed: {} нови, {} ажурирани/преместени, {} непроменети, {} неактивни прашања",
                sync.created, sync.updated, sync.unchanged, retired.size());
    }

    /** Ги додава или ажурира курсевите, квизовите и нивоата. Враќа за секое ниво каде му се прашањата. */
    private List<SeedLevelFile> syncCatalog(SeedCatalog catalog) {
        List<SeedLevelFile> files = new ArrayList<>();
        for (int ci = 0; ci < catalog.courses().size(); ci++) {
            SeedCatalog.SeedCourse sc = catalog.courses().get(ci);
            Topic topic = topicRepository.findBySlug(sc.slug()).orElseGet(Topic::new);
            topic.setSlug(sc.slug());
            topic.setArea(sc.area());
            topic.setName(sc.name());
            topic.setNameEn(sc.nameEn());
            topic.setDescription(sc.description());
            topic.setDescriptionEn(sc.descriptionEn());
            topic.setIcon(sc.icon());
            topic.setSortOrder(ci + 1);
            for (int qi = 0; qi < sc.quizzes().size(); qi++) {
                syncQuiz(topic, sc.quizzes().get(qi), qi + 1, catalog.levels());
            }
            Topic saved = topicRepository.saveAndFlush(topic);

            for (SeedCatalog.SeedQuiz sq : sc.quizzes()) {
                for (Level level : findQuiz(saved, sq.slug()).orElseThrow().getLevels()) {
                    files.add(new SeedLevelFile(level.getId(),
                            SeedCatalog.questionsPath(sc.slug(), sq.slug(), level.getNumber())));
                }
            }
        }
        return files;
    }

    private static Optional<Quiz> findQuiz(Topic topic, String slug) {
        return topic.getQuizzes().stream().filter(q -> q.getSlug().equals(slug)).findFirst();
    }

    private static void syncQuiz(Topic topic, SeedCatalog.SeedQuiz sq, int sortOrder,
                                 List<SeedCatalog.SeedLevel> levels) {
        Quiz quiz = findQuiz(topic, sq.slug()).orElseGet(() -> {
            Quiz q = new Quiz();
            q.setTopic(topic);
            q.setSlug(sq.slug());
            topic.getQuizzes().add(q);
            return q;
        });
        quiz.setName(sq.name());
        quiz.setNameEn(sq.nameEn());
        quiz.setDescription(sq.description());
        quiz.setDescriptionEn(sq.descriptionEn());
        quiz.setIcon(sq.icon());
        quiz.setSortOrder(sortOrder);

        for (SeedCatalog.SeedLevel sl : levels) {
            Level level = quiz.getLevels().stream()
                    .filter(l -> l.getNumber() == sl.number())
                    .findFirst()
                    .orElseGet(() -> {
                        Level l = new Level();
                        l.setQuiz(quiz);
                        l.setNumber(sl.number());
                        quiz.getLevels().add(l);
                        return l;
                    });
            level.setName(sl.name());
            level.setNameEn(sl.nameEn());
            level.setTimeLimitSeconds(sq.timeLimitSeconds(sl));
            level.setPassPercent(sl.passPercent());
        }
    }

    static Map<String, String> loadCategories(ObjectMapper objectMapper) throws IOException {
        try (InputStream in = new ClassPathResource(CATEGORIES_EN).getInputStream()) {
            return objectMapper.readValue(in, new TypeReference<>() {
            });
        }
    }

    private void createAdmin() {
        if (!userRepository.existsByUsernameIgnoreCase(adminUsername)) {
            userRepository.save(new AppUser(adminUsername, passwordEncoder.encode(adminPassword), Role.ADMIN));
            log.info("Креиран е админ корисник '{}'", adminUsername);
        }
    }

    /** Ниво во базата и фајлот со неговите прашања. */
    private record SeedLevelFile(Long levelId, String path) {
    }

    /** Прашање што веќе е во базата. */
    private record Existing(Long id, Long levelId, boolean active) {
    }

    /** Состојба на едно усогласување. */
    private static final class Sync {
        final List<Existing> all = new ArrayList<>();
        final Map<String, Existing> byText = new HashMap<>();
        final Map<String, String> categoriesEn;
        final Set<Long> seen = new HashSet<>();
        final Set<String> seenTexts = new HashSet<>();
        final Set<Long> seededLevels = new HashSet<>();
        int created;
        int updated;
        int unchanged;

        Sync(Map<String, String> categoriesEn) {
            this.categoriesEn = categoriesEn;
        }
    }

    private void syncLevel(SeedLevelFile file, Sync sync) throws IOException {
        List<SeedQuestion> seedQuestions;
        try (InputStream in = new ClassPathResource(file.path()).getInputStream()) {
            seedQuestions = objectMapper.readValue(in, new TypeReference<>() {
            });
        }
        sync.seededLevels.add(file.levelId());
        Level level = levelRepository.getReferenceById(file.levelId());

        List<SeedQuestion> valid = new ArrayList<>();
        for (int i = 0; i < seedQuestions.size(); i++) {
            SeedQuestion sq = seedQuestions.get(i);
            String problem = validate(sq);
            if (problem == null && !sync.seenTexts.add(key(sq.question()))) {
                problem = "веќе постои во друг фајл";
            }
            if (problem == null) {
                valid.add(sq);
            } else {
                log.warn("{}: прашање #{} е прескокнато ({})", file.path(), i + 1, problem);
            }
        }

        List<Long> known = valid.stream()
                .map(sq -> sync.byText.get(key(sq.question())))
                .filter(Objects::nonNull)
                .map(Existing::id)
                .toList();
        Map<Long, Question> questions = new HashMap<>();
        if (!known.isEmpty()) {
            questionRepository.findAllWithOptions(known).forEach(q -> questions.put(q.getId(), q));
        }

        for (SeedQuestion sq : valid) {
            Existing existing = sync.byText.get(key(sq.question()));
            if (existing == null) {
                questionRepository.save(newQuestion(level, sq, sync.categoriesEn));
                sync.created++;
                continue;
            }
            if (update(questions.get(existing.id()), level, sq, sync.categoriesEn)) {
                sync.updated++;
            } else {
                sync.unchanged++;
            }
            sync.seen.add(existing.id());
        }
    }

    private static Question newQuestion(Level level, SeedQuestion sq, Map<String, String> categoriesEn) {
        Question q = new Question();
        q.setLevel(level);
        setTexts(q, sq, categoriesEn);
        // случаен редослед при запишување, за точниот одговор да нема секогаш најмало id
        List<AnswerOption> options = new ArrayList<>();
        OptionText answer = answer(sq);
        options.add(new AnswerOption(answer.mk(), answer.en(), true));
        for (OptionText wrong : wrong(sq)) {
            options.add(new AnswerOption(wrong.mk(), wrong.en(), false));
        }
        Collections.shuffle(options);
        options.forEach(q::addOption);
        return q;
    }

    /** Го усогласува постоечкото прашање со seed записот. Враќа true ако нешто е сменето. */
    private static boolean update(Question q, Level level, SeedQuestion sq, Map<String, String> categoriesEn) {
        boolean changed = false;
        if (!q.getLevel().getId().equals(level.getId())) {
            q.setLevel(level);
            changed = true;
        }
        changed |= setTexts(q, sq, categoriesEn);
        if (!q.isActive()) {
            q.setActive(true);
            changed = true;
        }
        return syncOptions(q, sq) || changed;
    }

    private static boolean setTexts(Question q, SeedQuestion sq, Map<String, String> categoriesEn) {
        Translation en = sq.en();
        boolean changed = setIfDifferent(q.getCategory(), sq.category().trim(), q::setCategory);
        changed |= setIfDifferent(q.getCategoryEn(), categoriesEn.get(sq.category().trim()), q::setCategoryEn);
        changed |= setIfDifferent(q.getText(), sq.question().trim(), q::setText);
        changed |= setIfDifferent(q.getTextEn(), en == null ? null : en.question().trim(), q::setTextEn);
        changed |= setIfDifferent(q.getExplanation(), sq.explanation().trim(), q::setExplanation);
        changed |= setIfDifferent(q.getExplanationEn(), en == null ? null : en.explanation().trim(), q::setExplanationEn);
        return changed;
    }

    private static OptionText answer(SeedQuestion sq) {
        return new OptionText(sq.answer().trim(), sq.en() == null ? null : sq.en().answer().trim());
    }

    private static List<OptionText> wrong(SeedQuestion sq) {
        List<OptionText> result = new ArrayList<>();
        for (int i = 0; i < sq.wrong().size(); i++) {
            result.add(new OptionText(sq.wrong().get(i).trim(), sq.en() == null ? null : sq.en().wrong().get(i).trim()));
        }
        return result;
    }

    /**
     * Одговорите се менуваат на место (ист id), за старите обиди што покажуваат кон нив да останат
     * валидни. Точниот одговор е секогаш означен со знаменцето correct, никогаш со позиција.
     */
    private static boolean syncOptions(Question q, SeedQuestion sq) {
        AnswerOption correct = q.getOptions().stream().filter(AnswerOption::isCorrect).findFirst().orElse(null);
        List<AnswerOption> wrong = q.getOptions().stream()
                .filter(o -> !o.isCorrect())
                .sorted(Comparator.comparing(AnswerOption::getId))
                .toList();
        List<OptionText> wantedWrong = wrong(sq);
        if (correct == null || wrong.size() != wantedWrong.size()) {
            log.warn("Прашањето {} нема 1 точен и {} погрешни одговори; одговорите не се ажурирани",
                    q.getId(), wantedWrong.size());
            return false;
        }
        // одговор што веќе постои го задржува своето id, а сменетите влегуваат на преостанатите места
        List<OptionText> remaining = new ArrayList<>(wantedWrong);
        List<AnswerOption> replaced = new ArrayList<>();
        boolean changed = setOption(correct, answer(sq));
        for (AnswerOption option : wrong) {
            Optional<OptionText> match = remaining.stream().filter(t -> t.mk().equals(option.getText())).findFirst();
            if (match.isPresent()) {
                remaining.remove(match.get());
                changed |= setOption(option, match.get());
            } else {
                replaced.add(option);
            }
        }
        for (int i = 0; i < replaced.size(); i++) {
            changed |= setOption(replaced.get(i), remaining.get(i));
        }
        return changed;
    }

    private static boolean setOption(AnswerOption option, OptionText text) {
        boolean changed = setIfDifferent(option.getText(), text.mk(), option::setText);
        return setIfDifferent(option.getTextEn(), text.en(), option::setTextEn) || changed;
    }

    private static boolean setIfDifferent(String current, String wanted, java.util.function.Consumer<String> setter) {
        if (Objects.equals(current, wanted)) {
            return false;
        }
        setter.accept(wanted);
        return true;
    }

    /** Клуч за препознавање на исто прашање: без разлика во големи/мали букви и празни места. */
    static String key(String text) {
        return text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** Враќа опис на проблемот, или null ако прашањето е во ред. */
    static String validate(SeedQuestion q) {
        if (q.question() == null || q.question().isBlank()) {
            return "нема текст";
        }
        if (q.category() == null || q.category().isBlank()) {
            return "нема категорија";
        }
        if (q.explanation() == null || q.explanation().isBlank()) {
            return "нема објаснување";
        }
        if (q.answer() == null || q.answer().isBlank()) {
            return "нема точен одговор";
        }
        if (q.wrong() == null || q.wrong().size() != 3) {
            return "треба точно 3 погрешни одговори";
        }
        if (hasRepeatedOption(q.answer(), q.wrong())) {
            return "празен или повторен одговор";
        }
        return q.en() == null ? null : validateTranslation(q.en());
    }

    private static String validateTranslation(Translation en) {
        if (en.question() == null || en.question().isBlank() || en.explanation() == null || en.explanation().isBlank()
                || en.answer() == null || en.answer().isBlank() || en.wrong() == null || en.wrong().size() != 3) {
            return "нецелосен англиски превод";
        }
        return hasRepeatedOption(en.answer(), en.wrong()) ? "повторен одговор во англискиот превод" : null;
    }

    private static boolean hasRepeatedOption(String answer, List<String> wrong) {
        Set<String> options = new HashSet<>();
        options.add(answer.trim());
        return wrong.stream().anyMatch(w -> w == null || w.isBlank() || !options.add(w.trim()));
    }
}
