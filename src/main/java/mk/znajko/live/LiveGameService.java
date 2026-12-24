package mk.znajko.live;

import jakarta.annotation.PreDestroy;
import mk.znajko.avatar.AvatarService;
import mk.znajko.chat.QuestionContext;
import mk.znajko.live.LiveEvents.*;
import mk.znajko.live.LiveGame.LivePlayer;
import mk.znajko.live.LiveGame.LiveQuestion;
import mk.znajko.model.*;
import mk.znajko.repository.*;
import mk.znajko.security.AuthUser;
import mk.znajko.service.QuestionPicker;
import mk.znajko.service.QuizRules;
import mk.znajko.web.ApiException;
import mk.znajko.web.dto.GameDtos.*;
import mk.znajko.web.dto.QuizDtos.ReviewItemDto;
import mk.znajko.web.dto.QuizDtos.ReviewOptionDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Игра во живо (во стил на Kahoot): домаќинот креира игра и добива PIN, играчите влегуваат
 * со прекар, сите истовремено одговараат на истите прашања, а по секое прашање се прикажува табела.
 */
@Service
public class LiveGameService {

    private static final Logger log = LoggerFactory.getLogger(LiveGameService.class);
    private static final int MAX_PLAYERS = 60;
    private static final int LEADERBOARD_SIZE = 10;
    private static final List<GameStatus> ACTIVE = List.of(GameStatus.LOBBY, GameStatus.IN_PROGRESS);

    private final Map<String, LiveGame> games = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final SecureRandom random = new SecureRandom();

    private final SimpMessagingTemplate messaging;
    private final TransactionTemplate tx;
    private final GameSessionRepository sessionRepository;
    private final SessionQuestionRepository sessionQuestionRepository;
    private final PlayerRepository playerRepository;
    private final PlayerAnswerRepository playerAnswerRepository;
    private final AnswerOptionRepository optionRepository;
    private final LevelRepository levelRepository;
    private final AppUserRepository userRepository;
    private final QuestionPicker questionPicker;
    private final AvatarService avatarService;
    private final int quizSize;
    private final int maxPoints;

    public LiveGameService(SimpMessagingTemplate messaging, PlatformTransactionManager transactionManager,
                           GameSessionRepository sessionRepository,
                           SessionQuestionRepository sessionQuestionRepository, PlayerRepository playerRepository,
                           PlayerAnswerRepository playerAnswerRepository, AnswerOptionRepository optionRepository,
                           LevelRepository levelRepository, AppUserRepository userRepository,
                           QuestionPicker questionPicker, AvatarService avatarService,
                           @Value("${app.quiz.size}") int quizSize, @Value("${app.quiz.max-points}") int maxPoints) {
        this.messaging = messaging;
        this.tx = new TransactionTemplate(transactionManager);
        this.sessionRepository = sessionRepository;
        this.sessionQuestionRepository = sessionQuestionRepository;
        this.playerRepository = playerRepository;
        this.playerAnswerRepository = playerAnswerRepository;
        this.optionRepository = optionRepository;
        this.levelRepository = levelRepository;
        this.userRepository = userRepository;
        this.questionPicker = questionPicker;
        this.avatarService = avatarService;
        this.quizSize = quizSize;
        this.maxPoints = maxPoints;
    }

    /** Игрите што биле во тек пред рестарт на серверот не можат да продолжат. */
    @EventListener(ApplicationReadyEvent.class)
    public void closeStaleGames() {
        Integer closed = tx.execute(status -> sessionRepository.finishAll(ACTIVE));
        if (closed != null && closed > 0) {
            log.info("Затворени {} недовршени игри од претходното стартување", closed);
        }
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }

    // ------------------------------------------------------------------ домаќин

    @Transactional
    public GameInfoDto create(AuthUser host, Long levelId) {
        Level level = levelRepository.findById(levelId)
                .orElseThrow(() -> ApiException.notFound("error.level.notFound"));
        List<Question> questions = questionPicker.pickRandom(levelId, quizSize);
        if (questions.size() < quizSize) {
            throw ApiException.badRequest("error.level.empty");
        }

        GameSession session = new GameSession();
        session.setPin(generatePin());
        session.setHost(userRepository.getReferenceById(host.id()));
        session.setLevel(level);
        for (int i = 0; i < questions.size(); i++) {
            session.getQuestions().add(new SessionQuestion(session, questions.get(i), i));
        }
        sessionRepository.saveAndFlush(session);

        List<LiveQuestion> liveQuestions = session.getQuestions().stream()
                .map(sq -> {
                    Question q = sq.getQuestion();
                    return new LiveQuestion(sq.getId(), q.categoryText(), q.questionText(),
                            QuizRules.shuffledOptions(q, sq.getId()), q.correctOption().getId(), q.explanationText());
                })
                .toList();

        LiveGame game = new LiveGame(session.getPin(), session.getId(), host.id(), level.getQuiz().displayName(),
                level.nameText(), level.getTimeLimitSeconds(), liveQuestions);
        games.put(game.pin, game);
        log.info("Нова игра {} ({} - {}) од {}", game.pin, game.topicName.mk(), game.levelName.mk(), host.username());
        return info(game, host);
    }

    public void start(AuthUser host, String pin) {
        LiveGame game = activeGame(pin);
        requireHost(game, host);
        synchronized (game) {
            if (game.status != GameStatus.LOBBY) {
                throw ApiException.conflict("error.game.started");
            }
            if (game.players.isEmpty()) {
                throw ApiException.badRequest("error.game.noPlayers");
            }
            game.status = GameStatus.IN_PROGRESS;
            tx.executeWithoutResult(s -> sessionRepository.findById(game.sessionId).ifPresent(session -> {
                session.setStatus(GameStatus.IN_PROGRESS);
                session.setStartedAt(Instant.now());
            }));
            openNextQuestion(game);
        }
    }

    /** Домаќинот го затвора прашањето пред да истече времето. */
    public void closeQuestion(AuthUser host, String pin) {
        LiveGame game = activeGame(pin);
        requireHost(game, host);
        synchronized (game) {
            if (game.questionOpen) {
                closeCurrentQuestion(game);
            }
        }
    }

    /** Следно прашање, или крај на играта ако ова беше последното. */
    public void next(AuthUser host, String pin) {
        LiveGame game = activeGame(pin);
        requireHost(game, host);
        synchronized (game) {
            if (game.status != GameStatus.IN_PROGRESS) {
                throw ApiException.conflict("error.game.notRunning");
            }
            if (game.questionOpen) {
                throw ApiException.conflict("error.game.questionOpen");
            }
            if (game.isLastQuestion()) {
                finish(game);
            } else {
                openNextQuestion(game);
            }
        }
    }

    // ------------------------------------------------------------------ играчи

    public GameInfoDto info(String pin, AuthUser user) {
        LiveGame game = games.get(pin);
        if (game != null) {
            return info(game, user);
        }
        // играта не е во меморија: можеби е завршена (за преглед на прашањата)
        return tx.execute(s -> sessionRepository.findFirstByPinOrderByIdDesc(pin)
                .map(session -> new GameInfoDto(pin, GameStatus.FINISHED.name(),
                        session.getLevel().getQuiz().displayName(), session.getLevel().nameText(),
                        session.getQuestions().size(), List.of(),
                        user != null && session.getHost().getId().equals(user.id())))
                .orElseThrow(() -> ApiException.notFound("error.game.notFound")));
    }

    /** @param user најавен корисник, или null: играчите не мора да имаат сметка */
    public JoinResponse join(String pin, JoinRequest request, AuthUser user) {
        LiveGame game = activeGame(pin);
        String nickname = request.nickname().trim().replaceAll("\\s+", " ");
        synchronized (game) {
            requireCanJoin(game, nickname);
        }
        // обработката на сликата трае подолго, па е надвор од заклучениот дел за да не ја забавува играта
        String profileAvatar = user == null ? null
                : userRepository.findById(user.id()).map(AppUser::getAvatar).orElse(null);
        AvatarService.Choice avatar = avatarService.prepare(request.avatar(), request.avatarImage(), profileAvatar);

        LivePlayer player;
        synchronized (game) {
            requireCanJoin(game, nickname);
            String token = UUID.randomUUID().toString();
            Player saved = tx.execute(s -> {
                Player p = new Player();
                p.setSession(sessionRepository.getReferenceById(game.sessionId));
                p.setNickname(nickname);
                p.setAvatar(avatarService.save(avatar));
                p.setToken(token);
                return playerRepository.save(p);
            });
            player = new LivePlayer(saved.getId(), nickname, saved.getAvatar(), token);
            game.players.put(player.id, player);
            send(game, "PLAYERS", new PlayersPayload(game.playerList()));
        }
        return new JoinResponse(player.id, player.token, player.nickname, player.avatar, game.pin);
    }

    private void requireCanJoin(LiveGame game, String nickname) {
        if (game.status != GameStatus.LOBBY) {
            throw ApiException.conflict("error.game.started");
        }
        if (game.players.size() >= MAX_PLAYERS) {
            throw ApiException.conflict("error.game.full");
        }
        if (game.players.values().stream().anyMatch(p -> p.nickname.equalsIgnoreCase(nickname))) {
            throw ApiException.conflict("error.game.nicknameTaken");
        }
    }

    public void answer(String pin, LiveAnswerRequest request) {
        LiveGame game = activeGame(pin);
        synchronized (game) {
            LivePlayer player = authenticate(game, request.playerId(), request.token());
            if (!game.questionOpen) {
                throw ApiException.conflict("error.game.timeUp");
            }
            LiveQuestion question = game.current();
            if (!question.sessionQuestionId().equals(request.sessionQuestionId())) {
                throw ApiException.conflict("error.question.notCurrent");
            }
            if (game.currentResults.containsKey(player.id)) {
                throw ApiException.conflict("error.game.alreadyAnswered");
            }
            boolean validOption = question.options().stream().anyMatch(o -> o.id().equals(request.optionId()));
            if (!validOption) {
                throw ApiException.badRequest("error.answer.unknown");
            }

            long limitMs = game.timeLimitSeconds * 1000L;
            long elapsed = Duration.between(game.questionStartedAt, Instant.now()).toMillis();
            boolean correct = request.optionId().equals(question.correctOptionId())
                    && elapsed <= limitMs + QuizRules.GRACE_MS;
            int points = QuizRules.points(correct, elapsed, limitMs, maxPoints);
            player.score += points;

            game.currentResults.put(player.id, new PlayerResult(true, correct, points, player.score));
            game.optionCounts.merge(request.optionId(), 1, Integer::sum);

            int newScore = player.score;
            tx.executeWithoutResult(s -> {
                Player entity = playerRepository.findById(player.id).orElseThrow();
                entity.setScore(newScore);
                PlayerAnswer answer = new PlayerAnswer();
                answer.setPlayer(entity);
                answer.setSessionQuestion(sessionQuestionRepository.getReferenceById(question.sessionQuestionId()));
                answer.setSelectedOption(optionRepository.getReferenceById(request.optionId()));
                answer.setCorrect(correct);
                answer.setPoints(points);
                answer.setResponseTimeMs(elapsed);
                playerAnswerRepository.save(answer);
            });

            send(game, "ANSWER_COUNT", new AnswerCountPayload(game.currentResults.size(), game.players.size()));
            if (game.currentResults.size() >= game.players.size()) {
                closeCurrentQuestion(game);
            }
        }
    }

    /** По крајот на играта: сите прашања со точните одговори и одговорите на играчот. */
    @Transactional(readOnly = true)
    public LiveReviewDto review(String pin, PlayerAuth auth) {
        GameSession session = sessionRepository.findFirstByPinOrderByIdDesc(pin)
                .orElseThrow(() -> ApiException.notFound("error.game.notFound"));
        Player player = loadPlayer(session, auth.playerId(), auth.token());
        if (session.getStatus() != GameStatus.FINISHED) {
            throw ApiException.conflict("error.game.notFinished");
        }

        Map<Long, PlayerAnswer> answers = playerAnswerRepository.findByPlayerId(player.getId()).stream()
                .collect(Collectors.toMap(a -> a.getSessionQuestion().getId(), Function.identity()));
        List<ReviewItemDto> items = sessionQuestionRepository.findBySessionWithQuestion(session.getId()).stream()
                .map(sq -> {
                    Question q = sq.getQuestion();
                    PlayerAnswer a = answers.get(sq.getId());
                    List<ReviewOptionDto> options = q.getOptions().stream()
                            .map(o -> new ReviewOptionDto(o.getId(), o.localizedText(), o.isCorrect()))
                            .toList();
                    return new ReviewItemDto(sq.getId(), sq.getOrderIndex() + 1, q.categoryText(), q.questionText(),
                            options, a == null || a.getSelectedOption() == null ? null : a.getSelectedOption().getId(),
                            a != null && a.isCorrect(), a == null ? 0 : a.getPoints(), q.explanationText());
                })
                .toList();

        List<Player> ranking = playerRepository.findBySessionIdOrderByScoreDescJoinedAtAsc(session.getId());
        int rank = 1;
        for (Player p : ranking) {
            if (p.getScore() > player.getScore()) {
                rank++;
            }
        }
        return new LiveReviewDto(player.getNickname(), AvatarService.orDefault(player.getAvatar()), player.getScore(), rank, ranking.size(), items);
    }

    /** Контекст за чатботот: дозволено само откако играта ќе заврши (за да нема мамење). */
    @Transactional(readOnly = true)
    public QuestionContext chatContext(Long sessionQuestionId, Long playerId, String token) {
        SessionQuestion sq = sessionQuestionRepository.findById(sessionQuestionId)
                .orElseThrow(() -> ApiException.notFound("error.question.notFound"));
        GameSession session = sq.getSession();
        loadPlayer(session, playerId, token);
        if (session.getStatus() != GameStatus.FINISHED) {
            throw ApiException.forbidden("error.chat.afterGame");
        }
        Optional<PlayerAnswer> answer = playerAnswerRepository.findByPlayerIdAndSessionQuestionId(playerId,
                sessionQuestionId);
        return QuestionContext.of("player:" + playerId + ":sq:" + sessionQuestionId, sq.getQuestion(),
                answer.map(PlayerAnswer::getSelectedOption).orElse(null),
                answer.map(PlayerAnswer::isCorrect).orElse(false));
    }

    // ------------------------------------------------------------------ внатрешна логика (во synchronized)

    private void openNextQuestion(LiveGame game) {
        game.currentIndex++;
        game.questionOpen = true;
        game.questionStartedAt = Instant.now();
        game.currentResults.clear();
        game.optionCounts.clear();

        LiveQuestion q = game.current();
        long limitMs = game.timeLimitSeconds * 1000L;
        int index = game.currentIndex;
        game.timer = scheduler.schedule(() -> onTimeUp(game, index), limitMs + QuizRules.GRACE_MS,
                TimeUnit.MILLISECONDS);

        send(game, "QUESTION", new QuestionPayload(index + 1, game.questions.size(), q.sessionQuestionId(),
                q.category(), q.text(), q.options(), game.timeLimitSeconds,
                game.questionStartedAt.toEpochMilli() + limitMs));
    }

    private void onTimeUp(LiveGame game, int index) {
        try {
            synchronized (game) {
                if (game.questionOpen && game.currentIndex == index) {
                    closeCurrentQuestion(game);
                }
            }
        } catch (Exception e) {
            log.error("Грешка при затворање на прашање во игра {}", game.pin, e);
        }
    }

    private void closeCurrentQuestion(LiveGame game) {
        game.questionOpen = false;
        if (game.timer != null) {
            game.timer.cancel(false);
        }
        // играчите што не одговориле добиваат 0 поени
        Map<Long, PlayerResult> results = new HashMap<>(game.currentResults);
        for (LivePlayer p : game.players.values()) {
            results.putIfAbsent(p.id, new PlayerResult(false, false, 0, p.score));
        }
        LiveQuestion q = game.current();
        send(game, "QUESTION_RESULT", new QuestionResultPayload(game.currentIndex + 1, game.questions.size(),
                q.sessionQuestionId(), q.correctOptionId(), q.explanation(), new HashMap<>(game.optionCounts),
                results, game.leaderboard(LEADERBOARD_SIZE), game.isLastQuestion()));
    }

    private void finish(LiveGame game) {
        game.status = GameStatus.FINISHED;
        tx.executeWithoutResult(s -> sessionRepository.findById(game.sessionId).ifPresent(session -> {
            session.setStatus(GameStatus.FINISHED);
            session.setFinishedAt(Instant.now());
        }));
        send(game, "GAME_OVER", new GameOverPayload(game.leaderboard(Integer.MAX_VALUE)));
        // по половина час ја бришеме од меморија; прегледот потоа се чита од базата
        scheduler.schedule(() -> games.remove(game.pin, game), 30, TimeUnit.MINUTES);
    }

    // ------------------------------------------------------------------ помошни

    private GameInfoDto info(LiveGame game, AuthUser user) {
        synchronized (game) {
            return new GameInfoDto(game.pin, game.status.name(), game.topicName, game.levelName,
                    game.questions.size(), game.playerList(), user != null && user.id().equals(game.hostUserId));
        }
    }

    private LiveGame activeGame(String pin) {
        LiveGame game = games.get(pin);
        if (game == null) {
            throw ApiException.notFound("error.game.notActive");
        }
        return game;
    }

    private void requireHost(LiveGame game, AuthUser user) {
        if (user == null || !user.id().equals(game.hostUserId)) {
            throw ApiException.forbidden("error.game.hostOnly");
        }
    }

    private LivePlayer authenticate(LiveGame game, Long playerId, String token) {
        LivePlayer player = game.players.get(playerId);
        if (player == null || !player.token.equals(token)) {
            throw ApiException.forbidden("error.game.notPlayer");
        }
        return player;
    }

    private Player loadPlayer(GameSession session, Long playerId, String token) {
        return playerRepository.findById(playerId)
                .filter(p -> p.getSession().getId().equals(session.getId()) && p.getToken().equals(token))
                .orElseThrow(() -> ApiException.forbidden("error.game.notPlayer"));
    }

    private String generatePin() {
        for (int attempt = 0; attempt < 100; attempt++) {
            String pin = String.valueOf(100000 + random.nextInt(900000));
            if (!games.containsKey(pin) && !sessionRepository.existsByPinAndStatusIn(pin, ACTIVE)) {
                return pin;
            }
        }
        throw new IllegalStateException("Не може да се генерира PIN");
    }

    private void send(LiveGame game, String type, Object payload) {
        messaging.convertAndSend("/topic/game/" + game.pin, new GameEvent(type, payload));
    }
}
