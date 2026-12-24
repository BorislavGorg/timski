package mk.znajko;

import com.fasterxml.jackson.databind.ObjectMapper;
import mk.znajko.i18n.LocalizedText;
import mk.znajko.model.*;
import mk.znajko.repository.*;
import mk.znajko.security.AuthUser;
import mk.znajko.seed.DataSeeder;
import mk.znajko.seed.SeedCatalog;
import mk.znajko.service.QuizRules;
import mk.znajko.service.QuizService;
import mk.znajko.service.TopicService;
import mk.znajko.web.ApiException;
import mk.znajko.web.dto.QuizDtos.*;
import mk.znajko.web.dto.TopicDtos.LevelDto;
import mk.znajko.web.dto.TopicDtos.QuizDto;
import mk.znajko.web.dto.TopicDtos.TopicDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Целиот тек врз вистинската seed содржина, во H2 база во меморија:
 * Курс → Квиз → 3 нивоа × 50 прашања, обид од 15 случајни прашања, мешање на одговорите,
 * refresh, бодување, отклучување по квиз и повторливо seed-ирање.
 */
@ZnajkoTest
class QuizFlowTest {

    private static final AtomicInteger USERS = new AtomicInteger();
    /** Објавените квизови: бројките во тестовите се според каталогот, па не се менуваат со секој нов квиз. */
    private static final SeedCatalog CATALOG = publishedCatalog();

    @Autowired TopicRepository topicRepository;
    @Autowired QuizRepository quizRepository;
    @Autowired LevelRepository levelRepository;
    @Autowired QuestionRepository questionRepository;
    @Autowired QuizAttemptRepository attemptRepository;
    @Autowired AttemptQuestionRepository attemptQuestionRepository;
    @Autowired AppUserRepository userRepository;
    @Autowired QuizService quizService;
    @Autowired TopicService topicService;
    @Autowired DataSeeder dataSeeder;
    @Autowired PlatformTransactionManager transactionManager;

    // ------------------------------------------------------------------ содржина во базата

    @Test
    void databaseHasSixCoursesEighteenQuizzesFiftyFourLevelsAndFiftyQuestionsPerLevel() {
        int quizzes = CATALOG.quizCount();
        assertThat(quizzes).isGreaterThanOrEqualTo(18);
        assertThat(topicRepository.count()).isEqualTo(CATALOG.courses().size());
        assertThat(quizRepository.count()).isEqualTo(quizzes);
        assertThat(levelRepository.count()).isEqualTo(quizzes * 3L);

        Map<Long, Long> perLevel = questionRepository.countActivePerLevel().stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));
        assertThat(perLevel).hasSize(quizzes * 3);
        assertThat(perLevel.values()).allMatch(n -> n == 50);

        tx(() -> {
            for (Quiz quiz : quizRepository.findAll()) {
                assertThat(quiz.getLevels()).extracting(Level::getNumber).containsExactly(1, 2, 3);
                assertThat(quiz.getLevels()).extracting(Level::getName).containsExactly("Почетно", "Средно", "Напредно");
                assertThat(quiz.getLevels()).extracting(Level::getNameEn)
                        .containsExactly("Beginner", "Intermediate", "Advanced");
                assertEnglish(quiz.getNameEn(), quiz.getDescriptionEn(), quiz.getTopic().getNameEn(),
                        quiz.getTopic().getDescriptionEn());
            }
            for (Question q : questionRepository.findAllForSeeding()) {
                assertThat(q.getOptions()).as(q.getText()).hasSize(4);
                assertThat(q.getOptions().stream().filter(AnswerOption::isCorrect)).as(q.getText()).hasSize(1);
                assertEnglish(q.getTextEn(), q.getExplanationEn(), q.getCategoryEn());
                q.getOptions().forEach(o -> assertEnglish(o.getTextEn()));
            }
            return null;
        });
    }

    @Test
    void topicsApiShowsQuizzesWithBankOfFiftyAndFifteenPerAttempt() {
        List<TopicDto> topics = topicService.listTopics(null);
        assertThat(topics).extracting(TopicDto::slug)
                .containsExactlyElementsOf(CATALOG.courses().stream().map(SeedCatalog.SeedCourse::slug).toList())
                .contains("sport", "geography", "macedonia", "science", "world-history", "arts");
        for (int i = 0; i < topics.size(); i++) {
            TopicDto topic = topics.get(i);
            assertThat(topic.area()).isEqualTo(CATALOG.courses().get(i).area());
            assertThat(topic.quizzes()).extracting(QuizDto::slug).containsExactlyElementsOf(
                    CATALOG.courses().get(i).quizzes().stream().map(SeedCatalog.SeedQuiz::slug).toList());
            for (QuizDto quiz : topic.quizzes()) {
                assertThat(quiz.levels()).hasSize(3);
                for (LevelDto level : quiz.levels()) {
                    assertThat(level.questionCount()).isEqualTo(50);
                    assertThat(level.quizQuestions()).isEqualTo(15);
                    // без најава само првото ниво е отворено
                    assertThat(level.unlocked()).isEqualTo(level.number() == 1);
                }
            }
        }
    }

    // ------------------------------------------------------------------ избор на прашања

    @Test
    void attemptHasFifteenDistinctQuestionsFromTheChosenLevelOnly() {
        Level level = level("geography", "capitals", 2);
        AuthUser user = newUser();
        unlockAll(user, level);
        AttemptStartedDto started = quizService.start(user, level.getId());
        assertThat(started.totalQuestions()).isEqualTo(15);
        assertThat(started.quizName()).isEqualTo(new LocalizedText("Главни градови", "Capital Cities"));

        List<Question> questions = attemptQuestions(started.attemptId());
        assertThat(questions).hasSize(15);
        assertThat(questions).extracting(Question::getId).doesNotHaveDuplicates();
        assertThat(questions).allSatisfy(q -> {
            assertThat(q.getLevel().getId()).isEqualTo(level.getId());
            assertThat(q.isActive()).isTrue();
        });
    }

    @Test
    void questionSelectionAndOrderDifferBetweenAttempts() {
        Level level = level("sport", "football", 1);
        Set<List<Long>> orders = new HashSet<>();
        Set<Set<Long>> selections = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            List<Long> ids = attemptQuestions(quizService.start(newUser(), level.getId()).attemptId())
                    .stream().map(Question::getId).toList();
            orders.add(ids);
            selections.add(new HashSet<>(ids));
        }
        assertThat(orders).as("редослед на прашањата во 5 обиди").hasSize(5);
        assertThat(selections).as("избрани прашања во 5 обиди").hasSizeGreaterThan(1);
    }

    @Test
    void sameUserSeesNewQuestionsUntilTheBankOfFiftyIsUsedUp() {
        Level level = level("macedonia", "history", 1);
        AuthUser user = newUser();
        Set<Long> seen = new HashSet<>();
        for (int attempt = 0; attempt < 3; attempt++) {
            Long attemptId = quizService.start(user, level.getId()).attemptId();
            List<Long> ids = attemptQuestions(attemptId).stream().map(Question::getId).toList();
            assertThat(Collections.disjoint(seen, ids)).as("обид %d нема повторени прашања", attempt + 1).isTrue();
            seen.addAll(ids);
            answerAll(user, attemptId, Answer.TIMEOUT);
        }
        assertThat(seen).hasSize(45);

        // четвртиот обид ги зема преостанатите 5 и дополнува со 10 случајни од банката
        List<Long> fourth = attemptQuestions(quizService.start(user, level.getId()).attemptId())
                .stream().map(Question::getId).toList();
        assertThat(fourth).hasSize(15).doesNotHaveDuplicates();
        Set<Long> unseen = new HashSet<>(questionRepository.findIdsByLevel(level.getId()));
        unseen.removeAll(seen);
        assertThat(unseen).hasSize(5);
        assertThat(fourth).containsAll(unseen);
    }

    // ------------------------------------------------------------------ одговори

    @Test
    void refreshKeepsTheSameQuestionAndAnswerOrder() {
        AuthUser user = newUser();
        Long attemptId = quizService.start(user, level("sport", "tennis", 1).getId()).attemptId();

        QuestionViewDto first = quizService.current(user, attemptId);
        QuestionViewDto again = quizService.current(user, attemptId);
        assertThat(again.attemptQuestionId()).isEqualTo(first.attemptQuestionId());
        assertThat(again.text()).isEqualTo(first.text());
        assertThat(again.options()).extracting(OptionDto::id).containsExactlyElementsOf(
                first.options().stream().map(OptionDto::id).toList());
        assertThat(again.remainingMs()).isLessThanOrEqualTo(first.remainingMs());

        List<Long> before = attemptQuestions(attemptId).stream().map(Question::getId).toList();
        quizService.answer(user, attemptId, new AnswerRequest(first.attemptQuestionId(), null));
        QuestionViewDto second = quizService.current(user, attemptId);
        assertThat(second.index()).isEqualTo(2);
        assertThat(attemptQuestions(attemptId).stream().map(Question::getId).toList()).isEqualTo(before);
    }

    @Test
    void answersAreShuffledButCheckedByStableOptionId() {
        List<Question> all = tx(() -> {
            List<Question> qs = questionRepository.findAllForSeeding();
            qs.forEach(q -> q.getOptions().size());
            return qs;
        });
        int[] correctAt = new int[4];
        long seed = 1;
        for (Question q : all) {
            for (int round = 0; round < 4; round++, seed++) {
                List<OptionDto> shown = QuizRules.shuffledOptions(q, seed);
                assertThat(shown).extracting(OptionDto::id).containsExactlyInAnyOrderElementsOf(
                        q.getOptions().stream().map(AnswerOption::getId).toList());
                assertThat(QuizRules.shuffledOptions(q, seed)).isEqualTo(shown);
                for (int i = 0; i < shown.size(); i++) {
                    if (shown.get(i).id().equals(q.correctOption().getId())) {
                        correctAt[i]++;
                    }
                }
            }
        }
        int total = Arrays.stream(correctAt).sum();
        assertThat(total).isEqualTo(all.size() * 4);
        for (int i = 0; i < 4; i++) {
            double share = correctAt[i] / (double) total;
            assertThat(share).as("точниот одговор на позиција %d: %s", i + 1, Arrays.toString(correctAt))
                    .isBetween(0.20, 0.30);
        }
    }

    @Test
    void scoringForCorrectWrongAndTimeoutAndFinishedResultIsSaved() {
        AuthUser user = newUser();
        Level level = level("geography", "nature", 1);
        Long attemptId = quizService.start(user, level.getId()).attemptId();

        QuestionViewDto q1 = quizService.current(user, attemptId);
        AnswerResultDto correct = quizService.answer(user, attemptId,
                new AnswerRequest(q1.attemptQuestionId(), correctOptionId(q1.attemptQuestionId())));
        assertThat(correct.correct()).isTrue();
        assertThat(correct.points()).isGreaterThan(0);
        assertThat(correct.selectedOptionId()).isEqualTo(correct.correctOptionId());

        QuestionViewDto q2 = quizService.current(user, attemptId);
        Long wrongId = wrongOptionId(q2.attemptQuestionId());
        AnswerResultDto wrong = quizService.answer(user, attemptId, new AnswerRequest(q2.attemptQuestionId(), wrongId));
        assertThat(wrong.correct()).isFalse();
        assertThat(wrong.timedOut()).isFalse();
        assertThat(wrong.points()).isZero();
        assertThat(wrong.selectedOptionId()).isEqualTo(wrongId);
        assertThat(wrong.correctOptionId()).isNotEqualTo(wrongId);

        QuestionViewDto q3 = quizService.current(user, attemptId);
        AnswerResultDto timeout = quizService.answer(user, attemptId, new AnswerRequest(q3.attemptQuestionId(), null));
        assertThat(timeout.timedOut()).isTrue();
        assertThat(timeout.correct()).isFalse();
        assertThat(timeout.points()).isZero();

        // одговор од друго прашање не се прифаќа
        QuestionViewDto q4 = quizService.current(user, attemptId);
        assertThatThrownBy(() -> quizService.answer(user, attemptId,
                new AnswerRequest(q4.attemptQuestionId(), correct.correctOptionId())))
                .isInstanceOf(ApiException.class);
        // ниту одговор на прашање што не е тековното
        assertThatThrownBy(() -> quizService.answer(user, attemptId,
                new AnswerRequest(q1.attemptQuestionId(), correct.correctOptionId())))
                .isInstanceOf(ApiException.class);

        answerAll(user, attemptId, Answer.TIMEOUT);
        AttemptResultDto result = quizService.result(user, attemptId);
        assertThat(result.total()).isEqualTo(15);
        assertThat(result.correctCount()).isEqualTo(1);
        assertThat(result.score()).isEqualTo(correct.points());
        assertThat(result.passed()).isFalse();
        assertThat(result.quizSlug()).isEqualTo("nature");
        assertThat(result.items()).hasSize(15);
        assertThat(attemptRepository.findById(attemptId).orElseThrow().getStatus()).isEqualTo(AttemptStatus.FINISHED);
    }

    @Test
    void levelsUnlockPerQuiz() {
        AuthUser user = newUser();
        Level football1 = level("sport", "football", 1);
        Level football2 = level("sport", "football", 2);

        assertThat(unlocked(user, "sport", "football", 2)).isFalse();
        assertThatThrownBy(() -> quizService.start(user, football2.getId())).isInstanceOf(ApiException.class);
        assertThat(unlocked(user, "sport", "basketball", 1)).isTrue();

        Long attemptId = quizService.start(user, football1.getId()).attemptId();
        answerAll(user, attemptId, Answer.CORRECT);
        AttemptResultDto result = quizService.result(user, attemptId);
        assertThat(result.percent()).isEqualTo(100);
        assertThat(result.passed()).isTrue();
        assertThat(result.nextLevelId()).isEqualTo(football2.getId());
        assertThat(result.nextLevelUnlocked()).isTrue();

        assertThat(unlocked(user, "sport", "football", 2)).isTrue();
        assertThat(unlocked(user, "sport", "football", 3)).isFalse();
        assertThat(unlocked(user, "sport", "basketball", 2)).as("друг квиз не се отклучува").isFalse();
        assertThat(unlocked(user, "geography", "capitals", 2)).isFalse();
    }

    // ------------------------------------------------------------------ seed

    @Test
    void seedingAgainChangesNothingAndKeepsUsersAndResults() throws Exception {
        AuthUser user = newUser();
        Long attemptId = quizService.start(user, level("geography", "countries", 1).getId()).attemptId();
        answerAll(user, attemptId, Answer.TIMEOUT);

        Map<Long, List<Long>> before = optionIdsByQuestion();
        long users = userRepository.count();
        long attempts = attemptRepository.count();
        long levels = levelRepository.count();

        dataSeeder.run(new DefaultApplicationArguments());

        assertThat(optionIdsByQuestion()).isEqualTo(before);
        assertThat(topicRepository.count()).isEqualTo(CATALOG.courses().size());
        assertThat(quizRepository.count()).isEqualTo(CATALOG.quizCount());
        assertThat(levelRepository.count()).isEqualTo(levels);
        assertThat(userRepository.count()).isEqualTo(users);
        assertThat(attemptRepository.count()).isEqualTo(attempts);
        assertThat(quizService.result(user, attemptId).total()).isEqualTo(15);
    }

    // ------------------------------------------------------------------ помошни

    private enum Answer { CORRECT, TIMEOUT }

    private static SeedCatalog publishedCatalog() {
        try {
            return SeedCatalog.load(new ObjectMapper()).published();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void assertEnglish(String... texts) {
        for (String text : texts) {
            assertThat(text).isNotBlank().doesNotContainPattern("\\p{IsCyrillic}");
        }
    }

    private AuthUser newUser() {
        AppUser saved = userRepository.save(new AppUser("test-user-" + USERS.incrementAndGet(), "x", Role.USER));
        return new AuthUser(saved.getId(), saved.getUsername(), saved.getRole());
    }

    private Level level(String course, String quiz, int number) {
        return tx(() -> topicRepository.findBySlug(course).orElseThrow().getQuizzes().stream()
                .filter(q -> q.getSlug().equals(quiz)).findFirst().orElseThrow()
                .getLevels().stream().filter(l -> l.getNumber() == number).findFirst().orElseThrow());
    }

    private boolean unlocked(AuthUser user, String course, String quiz, int number) {
        return topicService.listTopics(user).stream()
                .filter(t -> t.slug().equals(course)).findFirst().orElseThrow()
                .quizzes().stream().filter(q -> q.slug().equals(quiz)).findFirst().orElseThrow()
                .levels().stream().filter(l -> l.number() == number).findFirst().orElseThrow()
                .unlocked();
    }

    /** Ги поминува претходните нивоа во истиот квиз, за да може да се игра даденото ниво. */
    private void unlockAll(AuthUser user, Level target) {
        for (int n = 1; n < target.getNumber(); n++) {
            int number = n;
            Level previous = tx(() -> levelRepository.findById(target.getId()).orElseThrow().getQuiz().getLevels()
                    .stream().filter(l -> l.getNumber() == number).findFirst().orElseThrow());
            Long attemptId = quizService.start(user, previous.getId()).attemptId();
            answerAll(user, attemptId, Answer.CORRECT);
        }
    }

    private void answerAll(AuthUser user, Long attemptId, Answer answer) {
        while (true) {
            QuestionViewDto q = quizService.current(user, attemptId);
            if (q.finished()) {
                return;
            }
            Long optionId = answer == Answer.CORRECT ? correctOptionId(q.attemptQuestionId()) : null;
            quizService.answer(user, attemptId, new AnswerRequest(q.attemptQuestionId(), optionId));
        }
    }

    private List<Question> attemptQuestions(Long attemptId) {
        return tx(() -> {
            QuizAttempt attempt = attemptRepository.findById(attemptId).orElseThrow();
            List<Question> questions = attempt.getQuestions().stream()
                    .sorted(Comparator.comparingInt(AttemptQuestion::getOrderIndex))
                    .map(AttemptQuestion::getQuestion)
                    .toList();
            questions.forEach(q -> q.getLevel().getId());
            return questions;
        });
    }

    private Long correctOptionId(Long attemptQuestionId) {
        return tx(() -> attemptQuestionRepository.findById(attemptQuestionId).orElseThrow()
                .getQuestion().correctOption().getId());
    }

    private Long wrongOptionId(Long attemptQuestionId) {
        return tx(() -> attemptQuestionRepository.findById(attemptQuestionId).orElseThrow()
                .getQuestion().getOptions().stream().filter(o -> !o.isCorrect()).findFirst().orElseThrow().getId());
    }

    private Map<Long, List<Long>> optionIdsByQuestion() {
        return tx(() -> questionRepository.findAllForSeeding().stream()
                .filter(Question::isActive)
                .collect(Collectors.toMap(Question::getId,
                        q -> q.getOptions().stream().map(AnswerOption::getId).sorted().toList())));
    }

    private <T> T tx(java.util.function.Supplier<T> work) {
        return new TransactionTemplate(transactionManager).execute(status -> work.get());
    }

}
