package mk.znajko;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mk.znajko.avatar.AvatarService;
import mk.znajko.model.AppUser;
import mk.znajko.model.Role;
import mk.znajko.repository.AppUserRepository;
import mk.znajko.repository.AvatarImageRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Сметката преку вистинското REST API: аватар, јазик, тема и преведени пораки за грешка. */
@ZnajkoTest
class AccountApiTest {

    private static final String PASSWORD = "test-password";
    private static final AtomicInteger USERS = new AtomicInteger();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AppUserRepository userRepository;
    @Autowired AvatarImageRepository imageRepository;
    @Autowired PasswordEncoder passwordEncoder;

    // ------------------------------------------------------------------ аватар

    @Test
    void registrationSavesTheChosenAvatarLanguageAndTheme() throws Exception {
        String name = newName();
        JsonNode user = ok(register(name, Map.of("avatar", "fox", "language", "en", "theme", "dark"))).get("user");
        assertThat(user.get("avatar").asText()).isEqualTo("fox");

        AppUser saved = userRepository.findByUsernameIgnoreCase(name).orElseThrow();
        assertThat(saved.getAvatar()).isEqualTo("fox");
        assertThat(saved.getLanguage()).isEqualTo("en");
        assertThat(saved.getTheme()).isEqualTo("dark");
    }

    @Test
    void userWithoutAChoiceGetsTheDefaultAvatar() throws Exception {
        JsonNode user = ok(register(newName(), Map.of())).get("user");
        assertThat(user.get("avatar").asText()).isEqualTo(AvatarService.DEFAULT);
        assertThat(user.get("language").isNull()).isTrue();
        assertThat(user.get("theme").isNull()).isTrue();

        // корисник од претходната верзија: колоните се празни
        String old = newName();
        userRepository.save(new AppUser(old, passwordEncoder.encode(PASSWORD), Role.USER));
        assertThat(login(old).get("user").get("avatar").asText()).isEqualTo(AvatarService.DEFAULT);
    }

    @Test
    void photoFromRegistrationIsStoredAndServedAsJpeg() throws Exception {
        JsonNode user = ok(register(newName(), Map.of("avatarImage", TestImages.dataUrl("png", 900, 600)))).get("user");
        String avatar = user.get("avatar").asText();
        assertThat(avatar).startsWith("upload:");

        // без најава: сликата ја гледаат и гостите во лобито
        MockHttpServletResponse response = call(HttpMethod.GET, "/api/avatars/" + avatar.substring(7), null, null, "mk");
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentType()).isEqualTo(MediaType.IMAGE_JPEG_VALUE);
        assertThat(response.getHeader("Cache-Control")).contains("immutable");
        BufferedImage image = TestImages.read(response.getContentAsByteArray());
        assertThat(image.getWidth()).isEqualTo(320);
        assertThat(image.getHeight()).isEqualTo(320);
    }

    @Test
    void avatarCanBeChangedLaterAndTheOldPhotoIsRemoved() throws Exception {
        String name = newName();
        String token = ok(register(name, Map.of("avatar", "cat"))).get("token").asText();

        String first = ok(changeAvatar(token, Map.of("avatarImage", TestImages.dataUrl("jpeg", 400, 400)))).get("avatar").asText();
        String second = ok(changeAvatar(token, Map.of("avatarImage", TestImages.dataUrl("jpeg", 500, 500)))).get("avatar").asText();
        assertThat(second).startsWith("upload:").isNotEqualTo(first);
        assertThat(imageRepository.existsById(first.substring(7))).isFalse();
        assertThat(imageRepository.existsById(second.substring(7))).isTrue();

        // повторен избор на истата слика ништо не менува
        assertThat(ok(changeAvatar(token, Map.of("avatar", second))).get("avatar").asText()).isEqualTo(second);
        assertThat(imageRepository.existsById(second.substring(7))).isTrue();

        assertThat(ok(changeAvatar(token, Map.of("avatar", "robot"))).get("avatar").asText()).isEqualTo("robot");
        assertThat(imageRepository.existsById(second.substring(7))).isFalse();
        assertThat(login(name).get("user").get("avatar").asText()).isEqualTo("robot");
    }

    @Test
    void unknownAndForeignAvatarsAreRejected() throws Exception {
        String foreign = ok(register(newName(), Map.of("avatarImage", TestImages.dataUrl("jpeg", 320, 320))))
                .get("user").get("avatar").asText();
        String token = ok(register(newName(), Map.of("avatar", "lion"))).get("token").asText();

        for (String avatar : new String[]{foreign, "dragon", "../../secret", "upload:1"}) {
            assertError(changeAvatar(token, Map.of("avatar", avatar)), 400,
                    "Choose one of the avatars or upload your own photo");
        }
        assertThat(ok(call(HttpMethod.GET, "/api/auth/me", token, null, "en")).get("avatar").asText()).isEqualTo("lion");
    }

    @Test
    void invalidPhotoDoesNotCreateAnAccount() throws Exception {
        String name = newName();
        String notAnImage = TestImages.dataUrl("png", "not an image".getBytes(StandardCharsets.UTF_8));
        assertError(register(name, Map.of("avatarImage", notAnImage)), 400,
                "This image type is not supported. Use JPG, PNG or WebP.");
        assertThat(userRepository.existsByUsernameIgnoreCase(name)).isFalse();
    }

    @Test
    void tooLargeRequestIsRejected() throws Exception {
        assertError(register(newName(), Map.of("avatarImage", "x".repeat(2_100_000))), 413, "The request is too large");
    }

    // ------------------------------------------------------------------ јазик и тема

    @Test
    void preferencesAreKeptAfterLoggingInAgain() throws Exception {
        String name = newName();
        String token = ok(register(name, Map.of())).get("token").asText();

        ok(call(HttpMethod.PATCH, "/api/auth/me/preferences", token, Map.of("language", "en"), "en"));
        JsonNode user = ok(call(HttpMethod.PATCH, "/api/auth/me/preferences", token, Map.of("theme", "dark"), "en"));
        assertThat(user.get("language").asText()).as("промената на темата не го брише јазикот").isEqualTo("en");

        JsonNode again = login(name).get("user");
        assertThat(again.get("language").asText()).isEqualTo("en");
        assertThat(again.get("theme").asText()).isEqualTo("dark");
    }

    @Test
    void unsupportedPreferencesAreRejected() throws Exception {
        String token = ok(register(newName(), Map.of())).get("token").asText();
        assertError(call(HttpMethod.PATCH, "/api/auth/me/preferences", token, Map.of("language", "de"), "en"),
                400, "This language is not supported");
        assertError(call(HttpMethod.PATCH, "/api/auth/me/preferences", token, Map.of("theme", "pink"), "mk"),
                400, "Темата не е поддржана");
        assertThat(call(HttpMethod.PATCH, "/api/auth/me/preferences", null, Map.of("theme", "dark"), "mk").getStatus())
                .isEqualTo(401);
    }

    @Test
    void errorsUseTheLanguageOfTheRequest() throws Exception {
        String name = newName();
        ok(register(name, Map.of()));

        Map<String, Object> wrong = Map.of("username", name, "password", "wrong-password");
        assertError(call(HttpMethod.POST, "/api/auth/login", null, wrong, "mk"), 401, "Погрешно корисничко име или лозинка");
        assertError(call(HttpMethod.POST, "/api/auth/login", null, wrong, "en"), 401, "Wrong username or password");
        assertError(call(HttpMethod.POST, "/api/auth/login", null, wrong, "de"), 401, "Погрешно корисничко име или лозинка");

        assertError(register(name, Map.of()), 409, "This username is already taken");
        Map<String, Object> shortName = Map.of("username", "ab", "password", PASSWORD);
        assertError(call(HttpMethod.POST, "/api/auth/register", null, shortName, "en"), 400,
                "The username must be 3 to 20 characters long");
    }

    @Test
    void contentIsReturnedInBothLanguages() throws Exception {
        JsonNode topics = ok(call(HttpMethod.GET, "/api/topics", null, null, "en"));
        JsonNode sport = topics.get(0);
        assertThat(sport.get("name").get("mk").asText()).isEqualTo("Спорт");
        assertThat(sport.get("name").get("en").asText()).isEqualTo("Sport");
        JsonNode football = sport.get("quizzes").get(0);
        assertThat(football.get("name").get("en").asText()).isEqualTo("Football");
        assertThat(football.get("levels").findValuesAsText("en")).containsExactly("Beginner", "Intermediate", "Advanced");
    }

    // ------------------------------------------------------------------ помошни

    private static String newName() {
        return "account_" + USERS.incrementAndGet();
    }

    private MockHttpServletResponse register(String username, Map<String, String> extra) throws Exception {
        Map<String, Object> body = new HashMap<>(extra);
        body.put("username", username);
        body.put("password", PASSWORD);
        return call(HttpMethod.POST, "/api/auth/register", null, body, "en");
    }

    private JsonNode login(String username) throws Exception {
        return ok(call(HttpMethod.POST, "/api/auth/login", null, Map.of("username", username, "password", PASSWORD), "en"));
    }

    private MockHttpServletResponse changeAvatar(String token, Map<String, Object> body) throws Exception {
        return call(HttpMethod.PUT, "/api/auth/me/avatar", token, body, "en");
    }

    private MockHttpServletResponse call(HttpMethod method, String url, String token, Object body, String lang)
            throws Exception {
        MockHttpServletRequestBuilder builder = request(method, url).header("Accept-Language", lang);
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        return mvc.perform(builder).andReturn().getResponse();
    }

    private JsonNode ok(MockHttpServletResponse response) throws Exception {
        String body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(body).isEqualTo(200);
        return json.readTree(body);
    }

    private void assertError(MockHttpServletResponse response, int status, String message) throws Exception {
        String body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(body).isEqualTo(status);
        assertThat(json.readTree(body).get("error").asText()).isEqualTo(message);
    }
}
