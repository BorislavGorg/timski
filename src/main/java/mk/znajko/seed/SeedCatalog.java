package mk.znajko.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Содржината на seed/catalog.json: курсеви → квизови, и нивоата што ги има секој квиз.
 * Прашањата за едно ниво се во seed/questions/{курс}/{квиз}-{ниво}.json. Полињата со наставка En се
 * англискиот превод.
 * <p>
 * Квиз што е запишан во каталогот, а уште ги нема фајловите со прашања за сите нивоа, не се објавува:
 * не влегува во базата и не се прикажува (види {@link #published()}).
 *
 * @param levels  нивоата на секој квиз (секој квиз ги добива сите)
 * @param courses курсевите по редослед на прикажување
 */
public record SeedCatalog(List<SeedLevel> levels, List<SeedCourse> courses) {

    public static final String PATH = "seed/catalog.json";

    public record SeedLevel(int number, String name, String nameEn, int timeLimitSeconds, int passPercent) {
    }

    /** area е областа за филтрирање во каталогот (tech, science...); името е во js/i18n, клуч area.{област}. */
    public record SeedCourse(String slug, String area, String name, String nameEn, String description, String descriptionEn,
                             String icon, List<SeedQuiz> quizzes) {
    }

    /**
     * @param icon  име на икона од фронтендот (js/icons.js)
     * @param times време за одговор по ниво во секунди, за квизови со пресметки или код; null = стандардното
     */
    public record SeedQuiz(String slug, String name, String nameEn, String description, String descriptionEn,
                           String icon, List<Integer> times) {

        public int timeLimitSeconds(SeedLevel level) {
            return times == null ? level.timeLimitSeconds() : times.get(level.number() - 1);
        }
    }

    public static SeedCatalog load(ObjectMapper objectMapper) throws IOException {
        try (InputStream in = new ClassPathResource(PATH).getInputStream()) {
            return objectMapper.readValue(in, SeedCatalog.class);
        }
    }

    /** Каталогот само со квизовите што имаат прашања за сите нивоа, и курсевите со барем еден таков квиз. */
    public SeedCatalog published() {
        List<SeedCourse> ready = courses.stream()
                .map(c -> new SeedCourse(c.slug(), c.area(), c.name(), c.nameEn(), c.description(), c.descriptionEn(),
                        c.icon(), c.quizzes().stream().filter(q -> hasAllQuestions(c, q)).toList()))
                .filter(c -> !c.quizzes().isEmpty())
                .toList();
        return new SeedCatalog(levels, ready);
    }

    public int quizCount() {
        return courses.stream().mapToInt(c -> c.quizzes().size()).sum();
    }

    private boolean hasAllQuestions(SeedCourse course, SeedQuiz quiz) {
        return levels.stream().allMatch(level ->
                new ClassPathResource(questionsPath(course.slug(), quiz.slug(), level.number())).exists());
    }

    public static String questionsPath(String courseSlug, String quizSlug, int levelNumber) {
        return "seed/questions/" + courseSlug + "/" + quizSlug + "-" + levelNumber + ".json";
    }
}
