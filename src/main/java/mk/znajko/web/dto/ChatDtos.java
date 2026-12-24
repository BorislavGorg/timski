package mk.znajko.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record ChatRequest(
            @NotBlank(message = "{validation.message.required}")
            @Size(max = 500, message = "{validation.message.size}")
            String message) {
    }

    public record LiveChatRequest(
            @NotNull Long playerId,
            @NotBlank String token,
            @NotBlank(message = "{validation.message.required}")
            @Size(max = 500, message = "{validation.message.size}")
            String message) {
    }

    public record ChatMessageDto(String role, String content) {
    }

    /**
     * @param remaining уште колку пораки може да прати корисникот за ова прашање
     * @param available false ако Claude API не е достапно (тогаш последната порака е резервен одговор)
     */
    public record ChatResponse(List<ChatMessageDto> messages, int remaining, boolean available) {
    }
}
