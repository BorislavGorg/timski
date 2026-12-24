package mk.znajko.live;

import mk.znajko.i18n.LocalizedText;
import mk.znajko.web.dto.GameDtos.PlayerDto;
import mk.znajko.web.dto.QuizDtos.OptionDto;

import java.util.List;
import java.util.Map;

/**
 * Настани што серверот ги праќа на /topic/game/{pin}.
 * Секој настан е {"type": "...", "payload": {...}}. Текстовите се на двата јазика, бидејќи истиот
 * настан го добиваат сите, а секој играч може да користи свој јазик.
 */
public final class LiveEvents {

    private LiveEvents() {
    }

    public record GameEvent(String type, Object payload) {
    }

    /** type = PLAYERS: некој влезе во лобито. */
    public record PlayersPayload(List<PlayerDto> players) {
    }

    /** type = QUESTION: ново прашање (без точниот одговор). endsAt е во милисекунди (epoch). */
    public record QuestionPayload(int index, int total, Long sessionQuestionId, LocalizedText category,
                                  LocalizedText text,
                                  List<OptionDto> options, int timeLimitSeconds, long endsAt) {
    }

    /** type = ANSWER_COUNT: колку играчи одговориле (за екранот на домаќинот). */
    public record AnswerCountPayload(int answered, int totalPlayers) {
    }

    /** Резултат на еден играч за тековното прашање. */
    public record PlayerResult(boolean answered, boolean correct, int points, int score) {
    }

    public record LeaderboardEntry(int rank, Long playerId, String nickname, String avatar, int score) {
    }

    /** type = QUESTION_RESULT: точниот одговор, статистика и табела. */
    public record QuestionResultPayload(int index, int total, Long sessionQuestionId, Long correctOptionId,
                                        LocalizedText explanation, Map<Long, Integer> optionCounts,
                                        Map<Long, PlayerResult> results, List<LeaderboardEntry> leaderboard,
                                        boolean last) {
    }

    /** type = GAME_OVER: конечна табела. */
    public record GameOverPayload(List<LeaderboardEntry> leaderboard) {
    }
}
