package mk.znajko.live;

import mk.znajko.i18n.LocalizedText;
import mk.znajko.model.GameStatus;
import mk.znajko.web.dto.GameDtos.PlayerDto;
import mk.znajko.web.dto.QuizDtos.OptionDto;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ScheduledFuture;

/**
 * Состојба на една игра во живо, во меморија. Базата ги чува играчите и одговорите,
 * а тука е она што се менува секоја секунда (тековно прашање, тајмер, кој одговорил).
 * Сите промени се прават во synchronized(game) блок.
 */
class LiveGame {

    record LiveQuestion(Long sessionQuestionId, LocalizedText category, LocalizedText text,
                        List<OptionDto> options, Long correctOptionId, LocalizedText explanation) {
    }

    static class LivePlayer {
        final Long id;
        final String nickname;
        final String avatar;
        final String token;
        final Instant joinedAt = Instant.now();
        int score;

        LivePlayer(Long id, String nickname, String avatar, String token) {
            this.id = id;
            this.nickname = nickname;
            this.avatar = avatar;
            this.token = token;
        }
    }

    final String pin;
    final Long sessionId;
    final Long hostUserId;
    final LocalizedText topicName;
    final LocalizedText levelName;
    final int timeLimitSeconds;
    final List<LiveQuestion> questions;

    final Map<Long, LivePlayer> players = new LinkedHashMap<>();

    GameStatus status = GameStatus.LOBBY;
    int currentIndex = -1;
    boolean questionOpen;
    Instant questionStartedAt;
    ScheduledFuture<?> timer;

    final Map<Long, LiveEvents.PlayerResult> currentResults = new HashMap<>();
    final Map<Long, Integer> optionCounts = new HashMap<>();

    LiveGame(String pin, Long sessionId, Long hostUserId, LocalizedText topicName, LocalizedText levelName,
             int timeLimitSeconds, List<LiveQuestion> questions) {
        this.pin = pin;
        this.sessionId = sessionId;
        this.hostUserId = hostUserId;
        this.topicName = topicName;
        this.levelName = levelName;
        this.timeLimitSeconds = timeLimitSeconds;
        this.questions = questions;
    }

    LiveQuestion current() {
        return questions.get(currentIndex);
    }

    boolean isLastQuestion() {
        return currentIndex >= questions.size() - 1;
    }

    List<PlayerDto> playerList() {
        return players.values().stream().map(p -> new PlayerDto(p.nickname, p.avatar)).toList();
    }

    List<LiveEvents.LeaderboardEntry> leaderboard(int limit) {
        List<LivePlayer> sorted = new ArrayList<>(players.values());
        sorted.sort(Comparator.comparingInt((LivePlayer p) -> -p.score).thenComparing(p -> p.joinedAt));
        List<LiveEvents.LeaderboardEntry> result = new ArrayList<>();
        int rank = 0;
        int previousScore = Integer.MIN_VALUE;
        for (int i = 0; i < sorted.size() && i < limit; i++) {
            LivePlayer p = sorted.get(i);
            if (p.score != previousScore) {
                rank = i + 1;
                previousScore = p.score;
            }
            result.add(new LiveEvents.LeaderboardEntry(rank, p.id, p.nickname, p.avatar, p.score));
        }
        return result;
    }
}
