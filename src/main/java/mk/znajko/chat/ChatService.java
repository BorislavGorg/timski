package mk.znajko.chat;

import mk.znajko.chat.ClaudeTutor.TutorUnavailableException;
import mk.znajko.chat.ClaudeTutor.Turn;
import mk.znajko.i18n.Messages;
import mk.znajko.model.ChatMessage;
import mk.znajko.model.ChatRole;
import mk.znajko.repository.ChatMessageRepository;
import mk.znajko.web.ApiException;
import mk.znajko.web.dto.ChatDtos.ChatMessageDto;
import mk.znajko.web.dto.ChatDtos.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

/** Разговорот со Знајко за едно прашање: историја во базата + повик до Claude. */
@Service
public class ChatService {

    private final ChatMessageRepository repository;
    private final ClaudeTutor tutor;
    private final Messages messages;
    private final TransactionTemplate tx;
    private final int maxUserMessages;

    public ChatService(ChatMessageRepository repository, ClaudeTutor tutor, Messages messages,
                       PlatformTransactionManager transactionManager,
                       @Value("${app.chatbot.max-user-messages}") int maxUserMessages) {
        this.repository = repository;
        this.tutor = tutor;
        this.messages = messages;
        this.tx = new TransactionTemplate(transactionManager);
        this.maxUserMessages = maxUserMessages;
    }

    public ChatResponse history(QuestionContext context) {
        List<ChatMessage> history = repository.findByConversationKeyOrderByIdAsc(context.conversationKey());
        return response(history.stream().map(ChatService::toDto).toList(), remaining(history), true);
    }

    /**
     * Ја праќа пораката до Claude. Повикот е надвор од трансакција (може да трае неколку секунди),
     * а прашањето и одговорот се зачувуваат заедно, само ако одговорот успее.
     */
    public ChatResponse send(QuestionContext context, String message) {
        String text = message.trim();
        List<ChatMessage> history = repository.findByConversationKeyOrderByIdAsc(context.conversationKey());
        if (remaining(history) <= 0) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "error.chat.limit");
        }

        List<ChatMessageDto> dtos = new ArrayList<>(history.stream().map(ChatService::toDto).toList());
        List<Turn> turns = history.stream().map(m -> new Turn(m.getRole(), m.getContent())).toList();
        try {
            String reply = tutor.reply(context, turns, text);
            tx.executeWithoutResult(s -> {
                repository.save(new ChatMessage(context.conversationKey(), ChatRole.USER, text));
                repository.save(new ChatMessage(context.conversationKey(), ChatRole.ASSISTANT, reply));
            });
            dtos.add(new ChatMessageDto("user", text));
            dtos.add(new ChatMessageDto("assistant", reply));
            return response(dtos, remaining(history) - 1, true);
        } catch (TutorUnavailableException e) {
            // резервен одговор: објаснувањето од авторите (не се зачувува)
            String fallback = messages.get(e.getMessage());
            if (context.explanation() != null && !context.explanation().isBlank()) {
                fallback += "\n\n" + messages.get("chat.explanation", context.explanation());
            }
            dtos.add(new ChatMessageDto("user", text));
            dtos.add(new ChatMessageDto("assistant", fallback));
            return response(dtos, remaining(history), false);
        }
    }

    private int remaining(List<ChatMessage> messages) {
        long sent = messages.stream().filter(m -> m.getRole() == ChatRole.USER).count();
        return (int) Math.max(0, maxUserMessages - sent);
    }

    private static ChatResponse response(List<ChatMessageDto> messages, int remaining, boolean available) {
        return new ChatResponse(messages, remaining, available);
    }

    private static ChatMessageDto toDto(ChatMessage m) {
        return new ChatMessageDto(m.getRole() == ChatRole.USER ? "user" : "assistant", m.getContent());
    }
}
