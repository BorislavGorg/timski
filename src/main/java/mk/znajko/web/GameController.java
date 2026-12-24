package mk.znajko.web;

import jakarta.validation.Valid;
import mk.znajko.live.LiveGameService;
import mk.znajko.security.AuthUser;
import mk.znajko.web.dto.GameDtos.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Игра во живо. Акциите одат преку REST, а настаните (ново прашање, резултати...)
 * серверот ги праќа преку WebSocket на /topic/game/{pin}.
 */
@RestController
@RequestMapping("/api/games")
public class GameController {

    private final LiveGameService liveGameService;

    public GameController(LiveGameService liveGameService) {
        this.liveGameService = liveGameService;
    }

    // --- домаќин (мора да е најавен)

    @PostMapping
    public GameInfoDto create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody CreateGameRequest request) {
        return liveGameService.create(user, request.levelId());
    }

    @PostMapping("/{pin}/start")
    public Map<String, Boolean> start(@AuthenticationPrincipal AuthUser user, @PathVariable String pin) {
        liveGameService.start(user, pin);
        return Map.of("ok", true);
    }

    @PostMapping("/{pin}/close")
    public Map<String, Boolean> close(@AuthenticationPrincipal AuthUser user, @PathVariable String pin) {
        liveGameService.closeQuestion(user, pin);
        return Map.of("ok", true);
    }

    @PostMapping("/{pin}/next")
    public Map<String, Boolean> next(@AuthenticationPrincipal AuthUser user, @PathVariable String pin) {
        liveGameService.next(user, pin);
        return Map.of("ok", true);
    }

    // --- играчи (без сметка)

    @GetMapping("/{pin}")
    public GameInfoDto info(@AuthenticationPrincipal AuthUser user, @PathVariable String pin) {
        return liveGameService.info(pin, user);
    }

    @PostMapping("/{pin}/join")
    public JoinResponse join(@AuthenticationPrincipal AuthUser user, @PathVariable String pin,
                             @Valid @RequestBody JoinRequest request) {
        return liveGameService.join(pin, request, user);
    }

    @PostMapping("/{pin}/answer")
    public Map<String, Boolean> answer(@PathVariable String pin, @Valid @RequestBody LiveAnswerRequest request) {
        liveGameService.answer(pin, request);
        return Map.of("accepted", true);
    }

    @PostMapping("/{pin}/review")
    public LiveReviewDto review(@PathVariable String pin, @Valid @RequestBody PlayerAuth auth) {
        return liveGameService.review(pin, auth);
    }
}
