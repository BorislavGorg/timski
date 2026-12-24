package mk.znajko.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mk.znajko.i18n.LocalizedText;
import mk.znajko.web.dto.QuizDtos.ReviewItemDto;

import java.util.List;

public final class GameDtos {

    private GameDtos() {
    }

    public record CreateGameRequest(@NotNull(message = "{validation.level.required}") Long levelId) {
    }

    /** Играч во лобито: прекар и аватар (во формат од AvatarService). */
    public record PlayerDto(String nickname, String avatar) {
    }

    public record GameInfoDto(String pin, String status, LocalizedText topicName, LocalizedText levelName,
                              int totalQuestions, List<PlayerDto> players, boolean isHost) {
    }

    /** avatar и avatarImage се како кај регистрацијата; без нив играчот го добива аватарот од профилот. */
    public record JoinRequest(
            @NotBlank(message = "{validation.nickname.required}")
            @Size(max = 20, message = "{validation.nickname.size}")
            String nickname,
            String avatar,
            String avatarImage) {
    }

    public record JoinResponse(Long playerId, String token, String nickname, String avatar, String pin) {
    }

    /** Секое барање од играч го носи неговиот таен токен. */
    public record PlayerAuth(@NotNull Long playerId, @NotBlank String token) {
    }

    public record LiveAnswerRequest(@NotNull Long playerId, @NotBlank String token,
                                    @NotNull Long sessionQuestionId, @NotNull Long optionId) {
    }

    /** Преглед на прашањата по завршување на играта, за еден играч. */
    public record LiveReviewDto(String nickname, String avatar, int score, int rank, int totalPlayers,
                                List<ReviewItemDto> items) {
    }
}
