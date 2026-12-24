package mk.znajko.seed;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Проверка на seed содржината без база: каталогот и сите фајлови со прашања.
 * Курс → Квиз → 3 нивоа → по 50 прашања, секое со 4 различни одговори од кои точно 1 е точен,
 * и сè на двата јазика. Квиз од каталогот може да нема ниеден фајл (во подготовка, не се објавува),
 * но не и дел од фајловите.
 */
class SeedContentTest {

    private static final int LEVELS_PER_QUIZ = 3;
    private static final int QUESTIONS_PER_LEVEL = 50;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void catalogHasCoursesWithQuizzesAndThreeLevels() throws IOException {
        SeedCatalog catalog = SeedCatalog.load(objectMapper);

        assertThat(catalog.levels()).extracting(SeedCatalog.SeedLevel::number).containsExactly(1, 2, 3);
        assertThat(catalog.levels()).extracting(SeedCatalog.SeedLevel::name)
                .containsExactly("Почетно", "Средно", "Напредно");
        assertThat(catalog.levels()).extracting(SeedCatalog.SeedLevel::nameEn)
                .containsExactly("Beginner", "Intermediate", "Advanced");
        assertThat(catalog.courses()).extracting(SeedCatalog.SeedCourse::slug).doesNotHaveDuplicates()
                .contains("sport", "geography", "macedonia", "science", "world-history", "arts");
        String texts = new ClassPathResource("static/js/i18n/mk.js").getContentAsString(StandardCharsets.UTF_8);
        String icons = new ClassPathResource("static/js/icons.js").getContentAsString(StandardCharsets.UTF_8);

        Set<String> quizNames = new HashSet<>();
        for (SeedCatalog.SeedCourse course : catalog.courses()) {
            assertThat(course.quizzes()).as("квизови во %s", course.slug()).hasSizeGreaterThanOrEqualTo(3);
            assertEnglish(course.slug(), course.nameEn(), course.descriptionEn());
            assertThat(texts).as("име на областа %s", course.area()).contains("'area." + course.area() + "':");
            assertThat(course.icon()).as("икона на %s", course.slug()).hasSizeLessThanOrEqualTo(16);
            Set<String> slugs = new HashSet<>();
            for (SeedCatalog.SeedQuiz quiz : course.quizzes()) {
                assertThat(slugs.add(quiz.slug())).as("уникатен slug %s/%s", course.slug(), quiz.slug()).isTrue();
                assertThat(quizNames.add(quiz.name())).as("уникатно име %s", quiz.name()).isTrue();
                assertThat(quiz.description()).as("опис на %s", quiz.slug()).isNotBlank();
                assertThat(quiz.slug()).matches("[a-z0-9-]{1,50}");
                assertEnglish(quiz.slug(), quiz.nameEn(), quiz.descriptionEn());
                assertThat(icons).as("икона %s", quiz.icon()).contains("  " + quiz.icon() + ": '");
                if (quiz.times() != null) {
                    assertThat(quiz.times()).as("време за %s", quiz.slug()).hasSize(LEVELS_PER_QUIZ)
                            .allMatch(seconds -> seconds >= 15 && seconds <= 120);
                }
            }
        }
    }

    @Test
    void everyLevelHasFiftyValidQuestions() throws IOException {
        SeedCatalog catalog = SeedCatalog.load(objectMapper).published();
        Map<String, String> categories = DataSeeder.loadCategories(objectMapper);
        Set<String> usedCategories = new HashSet<>();
        Map<String, String> seenTexts = new HashMap<>();
        Map<String, String> seenEnglish = new HashMap<>();
        Set<String> paths = new TreeSet<>();

        for (SeedCatalog.SeedCourse course : catalog.courses()) {
            for (SeedCatalog.SeedQuiz quiz : course.quizzes()) {
                for (int level = 1; level <= LEVELS_PER_QUIZ; level++) {
                    String path = SeedCatalog.questionsPath(course.slug(), quiz.slug(), level);
                    List<DataSeeder.SeedQuestion> questions = read(path);
                    paths.add(path);
                    assertThat(questions).as(path).hasSize(QUESTIONS_PER_LEVEL);

                    for (int i = 0; i < questions.size(); i++) {
                        DataSeeder.SeedQuestion q = questions.get(i);
                        String where = path + " #" + (i + 1);
                        assertThat(DataSeeder.validate(q)).as(where).isNull();
                        assertThat(q.explanation()).as(where + " објаснување").isNotBlank();

                        Set<String> options = new HashSet<>();
                        options.add(q.answer().trim());
                        q.wrong().forEach(w -> options.add(w.trim()));
                        assertThat(options).as(where + ": 4 различни одговори").hasSize(4);
                        assertThat(q.category()).as(where).hasSizeLessThanOrEqualTo(50);

                        String previous = seenTexts.put(DataSeeder.key(q.question()), where);
                        assertThat(previous).as(where + " е исто прашање како " + previous).isNull();

                        assertThat(q.en()).as(where + ": англиски превод").isNotNull();
                        assertEnglish(where, q.en().question(), q.en().answer(), q.en().explanation());
                        assertEnglish(where, q.en().wrong().toArray(String[]::new));
                        previous = seenEnglish.put(DataSeeder.key(q.en().question()), where);
                        assertThat(previous).as(where + " на англиски е исто прашање како " + previous).isNull();
                        assertThat(categories).as(where + ": превод на категоријата").containsKey(q.category());
                        usedCategories.add(q.category());
                    }
                }
            }
        }
        assertThat(paths).hasSize(catalog.quizCount() * LEVELS_PER_QUIZ);
        assertThat(questionFiles()).as("секој фајл припаѓа на комплетен квиз од каталогот").isEqualTo(paths);
        assertThat(categories.keySet()).as("нема непотребни категории").isEqualTo(usedCategories);
        assertEnglish("categories-en.json", categories.values().toArray(String[]::new));
    }

    /** Сите фајлови со прашања што постојат во проектот. */
    private static Set<String> questionFiles() throws IOException {
        Set<String> paths = new TreeSet<>();
        for (Resource file : new PathMatchingResourcePatternResolver().getResources("classpath:seed/questions/*/*.json")) {
            String url = file.getURL().toString();
            paths.add(url.substring(url.indexOf("seed/questions/")));
        }
        return paths;
    }

    private static void assertEnglish(String where, String... texts) {
        for (String text : texts) {
            assertThat(text).as(where).isNotBlank().doesNotContainPattern("\\p{IsCyrillic}");
        }
    }

    private List<DataSeeder.SeedQuestion> read(String path) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return objectMapper.readValue(in, new TypeReference<>() {
            });
        }
    }
}
