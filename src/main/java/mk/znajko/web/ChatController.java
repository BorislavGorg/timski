package mk.znajko.web;

import jakarta.validation.Valid;
import mk.znajko.chat.ChatService;
import mk.znajko.live.LiveGameService;
import mk.znajko.security.AuthUser;
import mk.znajko.service.QuizService;
import mk.znajko.web.dto.ChatDtos.ChatRequest;
import mk.znajko.web.dto.ChatDtos.ChatResponse;
import mk.znajko.web.dto.ChatDtos.LiveChatRequest;
import mk.znajko.web.dto.GameDtos.PlayerAuth;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Чатботот Знајко: објаснува прашања на кои играчот веќе одговорил. */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final QuizService quizService;
    private final LiveGameService liveGameService;

    public ChatController(ChatService chatService, QuizService quizService, LiveGameService liveGameService) {
        this.chatService = chatService;
        this.quizService = quizService;
        this.liveGameService = liveGameService;
    }

    // --- самостојно вежбање (најавен корисник)

    @GetMapping("/attempt/{attemptQuestionId}")
    public ChatResponse attemptHistory(@AuthenticationPrincipal AuthUser user, @PathVariable Long attemptQuestionId) {
        return chatService.history(quizService.chatContext(user, attemptQuestionId));
    }

    @PostMapping("/attempt/{attemptQuestionId}")
    public ChatResponse attemptSend(@AuthenticationPrincipal AuthUser user, @PathVariable Long attemptQuestionId,
                                    @Valid @RequestBody ChatRequest request) {
        return chatService.send(quizService.chatContext(user, attemptQuestionId), request.message());
    }

    // --- игра во живо (играч со таен токен, само по крајот на играта)

    @PostMapping("/live/{sessionQuestionId}/history")
    public ChatResponse liveHistory(@PathVariable Long sessionQuestionId, @Valid @RequestBody PlayerAuth auth) {
        return chatService.history(liveGameService.chatContext(sessionQuestionId, auth.playerId(), auth.token()));
    }

    @PostMapping("/live/{sessionQuestionId}")
    public ChatResponse liveSend(@PathVariable Long sessionQuestionId, @Valid @RequestBody LiveChatRequest request) {
        return chatService.send(liveGameService.chatContext(sessionQuestionId, request.playerId(), request.token()),
                request.message());
    }
}
