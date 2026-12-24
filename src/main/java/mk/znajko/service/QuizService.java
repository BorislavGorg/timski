package mk.znajko.service;

import mk.znajko.chat.QuestionContext;
import mk.znajko.model.*;
import mk.znajko.repository.AppUserRepository;
import mk.znajko.repository.AttemptQuestionRepository;
import mk.znajko.repository.LevelRepository;
import mk.znajko.repository.QuizAttemptRepository;
import mk.znajko.security.AuthUser;
import mk.znajko.web.ApiException;
import mk.znajko.web.dto.QuizDtos.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Самостојно вежбање: еден корисник, 15 случајни прашања од банката (50) на избраното ниво.
 * Изборот, редоследот на прашањата и редоследот на одговорите се зачувуваат со обидот,
 * па refresh на страницата го враќа истиот квиз.
 */
@Service
public class QuizService {

    private final QuizAttemptRepository attemptRepository;
    private final AttemptQuestionRepository attemptQuestionRepository;
    private final LevelRepository levelRepository;
    private final AppUserRepository userRepository;
    private final QuestionPicker questionPicker;
    private final TopicService topicService;
    private final int quizSize;
    private final int maxPoints;

    public QuizService(QuizAttemptRepository attemptRepository, AttemptQuestionRepository attemptQuestionRepository,
                       LevelRepository levelRepository,
                       AppUserRepository userRepository, QuestionPicker questionPicker, TopicService topicService,
                       @Value("${app.quiz.size}") int quizSize, @Value("${app.quiz.max-points}") int maxPoints) {
        this.attemptRepository = attemptRepository;
        this.attemptQuestionRepository = attemptQuestionRepository;
        this.levelRepository = levelRepository;
        this.userRepository = userRepository;
        this.questionPicker = questionPicker;
        this.topicService = topicService;
        this.quizSize = quizSize;
        this.maxPoints = maxPoints;
    }

    @Transactional
    public AttemptStartedDto start(AuthUser user, Long levelId) {
        Level level = levelRepository.findById(levelId)
                .orElseThrow(() -> ApiException.notFound("error.level.notFound"));
        if (!topicService.isUnlocked(level, user.id())) {
            throw ApiException.forbidden("error.level.locked");
        }
        List<Question> questions = questionPicker.pickForUser(levelId, user.id(), quizSize);
        if (questions.size() < quizSize) {
            throw ApiException.badRequest("error.level.empty");
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setUser(userRepository.getReferenceById(user.id()));
        attempt.setLevel(level);
        attempt.setTotalQuestions(questions.size());
        for (int i = 0; i < questions.size(); i++) {
            attempt.getQuestions().add(new AttemptQuestion(attempt, questions.get(i), i));
        }
        attemptRepository.save(attempt);
        return new AttemptStartedDto(attempt.getId(), level.getTopic().nameText(), level.getQuiz().nameText(),
                level.nameText(), questions.size());
    }

    /** Го враќа тековното (прво неодговорено) прашање и го стартува неговиот тајмер. */
    @Transactional
    public QuestionViewDto current(AuthUser user, Long attemptId) {
        QuizAttempt attempt = loadOwned(user, attemptId);
        Optional<AttemptQuestion> next = firstUnanswered(attempt);
        if (next.isEmpty()) {
            return QuestionViewDto.finished(attempt.getId(), attempt.getTotalQuestions(), attempt.getScore());
        }
        AttemptQuestion aq = next.get();
        if (aq.getShownAt() == null) {
            aq.setShownAt(Instant.now());
        }
        Level level = attempt.getLevel();
        long limitMs = level.getTimeLimitSeconds() * 1000L;
        long elapsed = Duration.between(aq.getShownAt(), Instant.now()).toMillis();
        Question q = aq.getQuestion();
        return new QuestionViewDto(false, attempt.getId(), aq.getId(), aq.getOrderIndex() + 1,
                attempt.getTotalQuestions(), level.getTopic().nameText(), level.getQuiz().nameText(), level.nameText(),
                q.categoryText(),
                q.questionText(), QuizRules.shuffledOptions(q, aq.getId()), level.getTimeLimitSeconds(),
                Math.max(0, limitMs - elapsed), attempt.getScore());
    }

    @Transactional
    public AnswerResultDto answer(AuthUser user, Long attemptId, AnswerRequest request) {
        QuizAttempt attempt = loadOwned(user, attemptId);
        AttemptQuestion aq = firstUnanswered(attempt)
                .orElseThrow(() -> ApiException.conflict("error.attempt.finished"));
        if (!aq.getId().equals(request.attemptQuestionId())) {
            throw ApiException.conflict("error.question.notCurrent");
        }

        Instant now = Instant.now();
        if (aq.getShownAt() == null) {
            aq.setShownAt(now);
        }
        Question question = aq.getQuestion();
        AnswerOption selected = null;
        if (request.optionId() != null) {
            selected = question.getOptions().stream()
                    .filter(o -> o.getId().equals(request.optionId()))
                    .findFirst()
                    .orElseThrow(() -> ApiException.badRequest("error.answer.unknown"));
        }

        long limitMs = attempt.getLevel().getTimeLimitSeconds() * 1000L;
        long elapsed = Duration.between(aq.getShownAt(), now).toMillis();
        boolean timedOut = selected == null || elapsed > limitMs + QuizRules.GRACE_MS;
        boolean correct = !timedOut && selected.isCorrect();
        int points = QuizRules.points(correct, elapsed, limitMs, maxPoints);

        aq.setAnsweredAt(now);
        aq.setSelectedOption(selected);
        aq.setCorrect(correct);
        aq.setPoints(points);
        attempt.setScore(attempt.getScore() + points);
        if (correct) {
            attempt.setCorrectCount(attempt.getCorrectCount() + 1);
        }

        boolean finished = firstUnanswered(attempt).isEmpty();
        if (finished) {
            attempt.setStatus(AttemptStatus.FINISHED);
            attempt.setFinishedAt(now);
        }
        return new AnswerResultDto(correct, timedOut, question.correctOption().getId(),
                selected == null ? null : selected.getId(), points, attempt.getScore(),
                question.explanationText(), finished);
    }

    @Transactional(readOnly = true)
    public AttemptResultDto result(AuthUser user, Long attemptId) {
        QuizAttempt attempt = loadOwned(user, attemptId);
        if (attempt.getStatus() != AttemptStatus.FINISHED) {
            throw ApiException.conflict("error.attempt.notFinished");
        }
        Level level = attempt.getLevel();
        Quiz quiz = level.getQuiz();
        Topic topic = quiz.getTopic();
        Optional<Level> next = topicService.nextLevel(level);
        boolean passed = attempt.percent() >= level.getPassPercent();

        List<ReviewItemDto> items = attempt.getQuestions().stream()
                .map(aq -> {
                    Question q = aq.getQuestion();
                    List<ReviewOptionDto> options = q.getOptions().stream()
                            .map(o -> new ReviewOptionDto(o.getId(), o.localizedText(), o.isCorrect()))
                            .toList();
                    return new ReviewItemDto(aq.getId(), aq.getOrderIndex() + 1, q.categoryText(), q.questionText(),
                            options, aq.getSelectedOption() == null ? null : aq.getSelectedOption().getId(),
                            aq.isCorrect(), aq.getPoints(), q.explanationText());
                })
                .toList();

        // време поминато во одговарање: од прикажување до одговор, за секое прашање
        long timeSpentMs = attempt.getQuestions().stream()
                .filter(aq -> aq.getShownAt() != null && aq.getAnsweredAt() != null)
                .mapToLong(aq -> Duration.between(aq.getShownAt(), aq.getAnsweredAt()).toMillis())
                .sum();

        return new AttemptResultDto(attempt.getId(), topic.getId(), topic.nameText(), quiz.getId(), quiz.getSlug(),
                quiz.nameText(), level.getId(), level.nameText(),
                level.getNumber(), attempt.getCorrectCount(), attempt.getTotalQuestions(), attempt.percent(),
                attempt.getScore(), level.getPassPercent(), passed,
                next.map(Level::getId).orElse(null), next.map(Level::nameText).orElse(null),
                next.map(l -> topicService.isUnlocked(l, user.id())).orElse(false), items,
                Math.round(timeSpentMs / 1000.0));
    }

    /**
     * Контекст за чатботот. Дозволено е само за прашања на кои корисникот веќе одговорил,
     * за ботот да не се користи за мамење.
     */
    @Transactional(readOnly = true)
    public QuestionContext chatContext(AuthUser user, Long attemptQuestionId) {
        AttemptQuestion aq = attemptQuestionRepository.findById(attemptQuestionId)
                .orElseThrow(() -> ApiException.notFound("error.question.notFound"));
        if (!aq.getAttempt().getUser().getId().equals(user.id())) {
            throw ApiException.forbidden("error.attempt.notYours");
        }
        if (!aq.isAnswered()) {
            throw ApiException.forbidden("error.chat.answerFirst");
        }
        return QuestionContext.of("attempt-q:" + aq.getId(), aq.getQuestion(), aq.getSelectedOption(),
                aq.isCorrect());
    }

    private QuizAttempt loadOwned(AuthUser user, Long attemptId) {
        QuizAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> ApiException.notFound("error.attempt.notFound"));
        if (!attempt.getUser().getId().equals(user.id())) {
            throw ApiException.forbidden("error.attempt.notYours");
        }
        return attempt;
    }

    private Optional<AttemptQuestion> firstUnanswered(QuizAttempt attempt) {
        return attempt.getQuestions().stream().filter(aq -> !aq.isAnswered()).findFirst();
    }
}
