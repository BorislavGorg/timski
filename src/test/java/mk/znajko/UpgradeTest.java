package mk.znajko;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Надградба на база од верзијата пред јазиците, темите и аватарите: апликацијата сама ги додава
 * новите колони и преводот, а корисниците, резултатите и id-ата на одговорите остануваат исти.
 */
class UpgradeTest {

    private static final String URL = "jdbc:h2:mem:znajko-upgrade;DB_CLOSE_DELAY=-1";

    @Test
    void oldDatabaseGetsTheNewColumnsAndKeepsItsData() {
        JdbcTemplate db = new JdbcTemplate(new DriverManagerDataSource(URL, "sa", ""));
        start().close();
        Long questions = count(db, "question WHERE active = TRUE");
        makeOld(db);
        db.update("INSERT INTO app_user (username, password_hash, role) VALUES ('old_user', 'x', 'USER')");
        Long userId = db.queryForObject("SELECT id FROM app_user WHERE username = 'old_user'", Long.class);
        Long levelId = db.queryForObject("SELECT MIN(id) FROM level", Long.class);
        db.update("INSERT INTO quiz_attempt (user_id, level_id, status, score, correct_count, total_questions, started_at) "
                + "VALUES (?, ?, 'FINISHED', 4200, 11, 15, CURRENT_TIMESTAMP)", userId, levelId);
        List<Map<String, Object>> options = db.queryForList("SELECT id, text, correct FROM answer_option ORDER BY id");

        start().close();

        assertThat(db.queryForMap("SELECT username, avatar, language, theme FROM app_user WHERE id = ?", userId))
                .containsEntry("USERNAME", "old_user")
                .containsEntry("AVATAR", null).containsEntry("LANGUAGE", null).containsEntry("THEME", null);
        assertThat(db.queryForObject("SELECT score FROM quiz_attempt WHERE user_id = ?", Integer.class, userId)).isEqualTo(4200);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM avatar_image", Long.class)).isZero();
        assertThat(db.queryForList("SELECT id, text, correct FROM answer_option ORDER BY id")).isEqualTo(options);

        assertThat(count(db, "question WHERE active = TRUE")).isEqualTo(questions).isGreaterThanOrEqualTo(2700);
        assertThat(count(db, "question WHERE text_en IS NULL OR explanation_en IS NULL OR category_en IS NULL")).isZero();
        assertThat(count(db, "answer_option WHERE text_en IS NULL")).isZero();
        assertThat(count(db, "topic WHERE name_en IS NULL OR description_en IS NULL")).isZero();
        assertThat(count(db, "quiz WHERE name_en IS NULL OR description_en IS NULL")).isZero();
        assertThat(count(db, "topic WHERE area IS NULL")).isZero();
        assertThat(count(db, "level WHERE name_en IS NULL")).isZero();
    }

    private static ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(ZnajkoApplication.class).run(
                "--server.port=0", "--spring.datasource.url=" + URL, "--spring.h2.console.enabled=false",
                "--app.chatbot.enabled=false", "--spring.jpa.hibernate.ddl-auto=update");
    }

    /** Ја враќа шемата како што беше: без колоните и табелата од оваа верзија. */
    private static void makeOld(JdbcTemplate db) {
        db.execute("DROP TABLE avatar_image");
        db.execute("ALTER TABLE app_user DROP COLUMN avatar, language, theme");
        db.execute("ALTER TABLE player DROP COLUMN avatar");
        db.execute("ALTER TABLE topic DROP COLUMN name_en, description_en, area");
        db.execute("ALTER TABLE quiz DROP COLUMN name_en, description_en");
        db.execute("ALTER TABLE level DROP COLUMN name_en");
        db.execute("ALTER TABLE question DROP COLUMN category_en, text_en, explanation_en");
        db.execute("ALTER TABLE answer_option DROP COLUMN text_en");
    }

    private static Long count(JdbcTemplate db, String table) {
        return db.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }
}
