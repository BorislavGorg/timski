package mk.znajko.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mk.znajko.TestImages;
import mk.znajko.ZnajkoTest;
import mk.znajko.avatar.AvatarService;
import mk.znajko.model.AppUser;
import mk.znajko.model.Role;
import mk.znajko.repository.AppUserRepository;
import mk.znajko.repository.AvatarImageRepository;
import mk.znajko.repository.LevelRepository;
import mk.znajko.repository.PlayerRepository;
import mk.znajko.security.AuthUser;
import mk.znajko.service.AuthService;
import mk.znajko.web.ApiException;
import mk.znajko.web.dto.AuthDtos.AvatarRequest;
import mk.znajko.web.dto.GameDtos.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.support.AbstractSubscribableChannel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Цела игра во живо: аватарите и двата јазика низ настаните што ги добиваат играчите. */
@ZnajkoTest
class LiveGameTest {

    private static final AtomicInteger USERS = new AtomicInteger();

    @Autowired LiveGameService games;
    @Autowired AuthService authService;
    @Autowired AppUserRepository userRepository;
    @Autowired PlayerRepository playerRepository;
    @Autowired AvatarImageRepository imageRepository;
    @Autowired LevelRepository levelRepository;
    @Autowired ObjectMapper json;
    @Autowired @Qualifier("brokerChannel") AbstractSubscribableChannel broker;

    /** Настаните како што одат преку WebSocket. */
    private final List<JsonNode> events = new CopyOnWriteArrayList<>();
    private final MessageHandler listener = message -> {
        if (message.getPayload() instanceof byte[] bytes && bytes.length > 0) {
            try {
                events.add(json.readTree(bytes));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    };

    @BeforeEach
    void listen() {
        broker.subscribe(listener);
    }

    @AfterEach
    void stopListening() {
        broker.unsubscribe(listener);
    }

    @Test
    void avatarsFollowThePlayersFromTheLobbyToThePodium() {
        AuthUser host = user(null);
        AuthUser member = user("penguin");
        String pin = games.create(host, levelId()).pin();

        JoinResponse guest = games.join(pin, new JoinRequest("Гостин", "zara", null), null);
        JoinResponse plain = games.join(pin, new JoinRequest("Без аватар", null, null), null);
        JoinResponse photo = games.join(pin, new JoinRequest("Со слика", null, TestImages.dataUrl("png", 640, 480)), null);
        JoinResponse signedIn = games.join(pin, new JoinRequest("Најавен", null, null), member);

        assertThat(guest.avatar()).isEqualTo("zara");
        assertThat(plain.avatar()).isEqualTo(AvatarService.DEFAULT);
        assertThat(photo.avatar()).startsWith("upload:");
        assertThat(signedIn.avatar()).as("аватарот од профилот").isEqualTo("penguin");
        assertThat(playerRepository.findById(photo.playerId()).orElseThrow().getAvatar()).isEqualTo(photo.avatar());

        List<PlayerDto> lobby = List.of(new PlayerDto("Гостин", "zara"), new PlayerDto("Без аватар", "owl"),
                new PlayerDto("Со слика", photo.avatar()), new PlayerDto("Најавен", "penguin"));
        assertThat(games.info(pin, null).players()).containsExactlyInAnyOrderElementsOf(lobby);

        games.start(host, pin);
        JsonNode question = event("QUESTION");
        assertBilingual(question.get("text"));
        assertBilingual(question.get("category"));
        assertThat(question.get("options")).hasSize(4).allSatisfy(o -> assertBilingual(o.get("text")));

        for (int i = 0; i < 15; i++) {
            games.closeQuestion(host, pin);
            games.next(host, pin);
        }
        assertBilingual(event("QUESTION_RESULT").get("explanation"));
        JsonNode podium = event("GAME_OVER").get("leaderboard");
        assertThat(podium).extracting(e -> new PlayerDto(e.get("nickname").asText(), e.get("avatar").asText()))
                .containsExactlyInAnyOrderElementsOf(lobby);

        LiveReviewDto review = games.review(pin, new PlayerAuth(photo.playerId(), photo.token()));
        assertThat(review.avatar()).isEqualTo(photo.avatar());
        assertThat(review.items()).hasSize(15).allSatisfy(item -> {
            assertThat(item.text().mk()).isNotEqualTo(item.text().en());
            assertThat(item.explanation().en()).doesNotContainPattern("\\p{IsCyrillic}");
        });
    }

    @Test
    void unknownAvatarAndTakenNicknameAreRejected() {
        String pin = games.create(user(null), levelId()).pin();
        assertError(() -> games.join(pin, new JoinRequest("Ана", "dragon", null), null), "error.avatar.unknown");
        assertThat(games.info(pin, null).players()).isEmpty();

        games.join(pin, new JoinRequest("Ана", "luna", null), null);
        assertError(() -> games.join(pin, new JoinRequest("ана", "max", null), null), "error.game.nicknameTaken");
        assertError(() -> games.join("000000", new JoinRequest("Ана", "max", null), null), "error.game.notActive");
    }

    /** Корисникот ја менува профилната слика, а старата сè уште се гледа во играта каде што учествува. */
    @Test
    void photoUsedInAGameSurvivesAProfileChange() {
        AuthUser member = user(null);
        String photo = authService.updateAvatar(member, new AvatarRequest(null, TestImages.dataUrl("jpeg", 400, 400))).avatar();
        String pin = games.create(user(null), levelId()).pin();
        assertThat(games.join(pin, new JoinRequest("Играч", null, null), member).avatar()).isEqualTo(photo);

        authService.updateAvatar(member, new AvatarRequest("leo", null));
        assertThat(imageRepository.existsById(photo.substring(7))).isTrue();
        assertThat(games.info(pin, null).players()).containsExactly(new PlayerDto("Играч", photo));
    }

    // ------------------------------------------------------------------ помошни

    private AuthUser user(String avatar) {
        AppUser user = new AppUser("live-user-" + USERS.incrementAndGet(), "x", Role.USER);
        user.setAvatar(avatar);
        AppUser saved = userRepository.save(user);
        return new AuthUser(saved.getId(), saved.getUsername(), saved.getRole());
    }

    private Long levelId() {
        return levelRepository.findAll().get(0).getId();
    }

    /** Последниот настан од типот; се праќаат од друга нишка, па по потреба се чека кратко. */
    private JsonNode event(String type) {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(5));
        while (Instant.now().isBefore(deadline)) {
            List<JsonNode> found = events.stream().filter(e -> type.equals(e.path("type").asText())).toList();
            if (!found.isEmpty()) {
                return found.get(found.size() - 1).get("payload");
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("Нема настан " + type);
    }

    private static void assertBilingual(JsonNode text) {
        assertThat(text.get("mk").asText()).isNotBlank();
        assertThat(text.get("en").asText()).isNotBlank().doesNotContainPattern("\\p{IsCyrillic}");
    }

    private static void assertError(Runnable action, String key) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getMessageKey()).isEqualTo(key));
    }
}
