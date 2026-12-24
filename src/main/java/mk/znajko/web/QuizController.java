package mk.znajko.web;

import jakarta.validation.Valid;
import mk.znajko.security.AuthUser;
import mk.znajko.service.QuizService;
import mk.znajko.web.dto.QuizDtos.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Самостојно вежбање. */
@RestController
@RequestMapping("/api/attempts")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping
    public AttemptStartedDto start(@AuthenticationPrincipal AuthUser user,
                                   @Valid @RequestBody StartAttemptRequest request) {
        return quizService.start(user, request.levelId());
    }

    @GetMapping("/{attemptId}/current")
    public QuestionViewDto current(@AuthenticationPrincipal AuthUser user, @PathVariable Long attemptId) {
        return quizService.current(user, attemptId);
    }

    @PostMapping("/{attemptId}/answer")
    public AnswerResultDto answer(@AuthenticationPrincipal AuthUser user, @PathVariable Long attemptId,
                                  @Valid @RequestBody AnswerRequest request) {
        return quizService.answer(user, attemptId, request);
    }

    @GetMapping("/{attemptId}/result")
    public AttemptResultDto result(@AuthenticationPrincipal AuthUser user, @PathVariable Long attemptId) {
        return quizService.result(user, attemptId);
    }
}
