package mk.znajko.service;

import mk.znajko.model.Level;
import mk.znajko.model.Quiz;
import mk.znajko.model.Topic;
import mk.znajko.repository.QuestionRepository;
import mk.znajko.repository.QuizAttemptRepository;
import mk.znajko.repository.TopicRepository;
import mk.znajko.security.AuthUser;
import mk.znajko.web.dto.TopicDtos.LevelDto;
import mk.znajko.web.dto.TopicDtos.QuizDto;
import mk.znajko.web.dto.TopicDtos.TopicDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Курсеви → квизови → нивоа, и напредокот на корисникот низ нив. */
@Service
public class TopicService {

    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final int quizSize;
    private final int bankSize;

    public TopicService(TopicRepository topicRepository, QuestionRepository questionRepository,
                        QuizAttemptRepository attemptRepository, @Value("${app.quiz.size}") int quizSize,
                        @Value("${app.quiz.bank-size}") int bankSize) {
        this.topicRepository = topicRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.quizSize = quizSize;
        this.bankSize = bankSize;
    }

    /**
     * Сите курсеви со квизовите и нивоата. За најавен корисник го пресметува и напредокот.
     * Квиз на кој му недостигаат прашања во кое било ниво не се прикажува, ниту курс без квизови.
     */
    @Transactional(readOnly = true)
    public List<TopicDto> listTopics(AuthUser user) {
        Map<Long, Integer> best = user == null ? Map.of() : bestPercentPerLevel(user.id());
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : questionRepository.countActivePerLevel()) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return topicRepository.findAllByOrderBySortOrderAsc().stream()
                .map(topic -> toDto(topic, best, counts, user != null))
                .filter(topic -> !topic.quizzes().isEmpty())
                .toList();
    }

    /** Првото ниво на секој квиз е отклучено; секое следно бара да се помине претходното во истиот квиз. */
    @Transactional(readOnly = true)
    public boolean isUnlocked(Level level, Long userId) {
        return isUnlocked(level, bestPercentPerLevel(userId));
    }

    /** Следното ниво во истиот квиз, ако постои. */
    public Optional<Level> nextLevel(Level level) {
        return level.getQuiz().getLevels().stream()
                .filter(l -> l.getNumber() == level.getNumber() + 1)
                .findFirst();
    }

    private boolean isUnlocked(Level level, Map<Long, Integer> best) {
        if (level.getNumber() <= 1) {
            return true;
        }
        return level.getQuiz().getLevels().stream()
                .filter(l -> l.getNumber() == level.getNumber() - 1)
                .findFirst()
                .map(prev -> best.getOrDefault(prev.getId(), -1) >= prev.getPassPercent())
                .orElse(true);
    }

    private Map<Long, Integer> bestPercentPerLevel(Long userId) {
        Map<Long, Integer> best = new HashMap<>();
        for (Object[] row : attemptRepository.findBestPercentPerLevel(userId)) {
            best.put((Long) row[0], ((Number) row[1]).intValue());
        }
        return best;
    }

    private TopicDto toDto(Topic topic, Map<Long, Integer> best, Map<Long, Long> counts, boolean loggedIn) {
        List<QuizDto> quizzes = topic.getQuizzes().stream()
                .filter(quiz -> isComplete(quiz, counts))
                .map(quiz -> toDto(quiz, best, counts, loggedIn))
                .toList();
        return new TopicDto(topic.getId(), topic.getSlug(), topic.getArea(), topic.nameText(),
                topic.descriptionText(), topic.getIcon(), quizzes);
    }

    private boolean isComplete(Quiz quiz, Map<Long, Long> counts) {
        return !quiz.getLevels().isEmpty() && quiz.getLevels().stream()
                .allMatch(level -> counts.getOrDefault(level.getId(), 0L) >= bankSize);
    }

    private QuizDto toDto(Quiz quiz, Map<Long, Integer> best, Map<Long, Long> counts, boolean loggedIn) {
        List<LevelDto> levels = quiz.getLevels().stream()
                .map(level -> {
                    Integer bestPercent = best.get(level.getId());
                    boolean passed = bestPercent != null && bestPercent >= level.getPassPercent();
                    boolean unlocked = loggedIn ? isUnlocked(level, best) : level.getNumber() == 1;
                    long questionCount = counts.getOrDefault(level.getId(), 0L);
                    return new LevelDto(level.getId(), level.getNumber(), level.nameText(),
                            questionCount, (int) Math.min(quizSize, questionCount), level.getTimeLimitSeconds(),
                            level.getPassPercent(), unlocked, passed, bestPercent);
                })
                .toList();
        return new QuizDto(quiz.getId(), quiz.getSlug(), quiz.nameText(), quiz.descriptionText(), quiz.getIcon(),
                levels);
    }
}
