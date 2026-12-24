package mk.znajko.web.dto;

import jakarta.validation.constraints.NotNull;

import mk.znajko.i18n.LocalizedText;

import java.util.List;

/** Текстовите од содржината се на двата јазика ({@link LocalizedText}). */
public final class QuizDtos {

    private QuizDtos() {
    }

    public record StartAttemptRequest(@NotNull(message = "{validation.level.required}") Long levelId) {
    }

    public record AttemptStartedDto(Long attemptId, LocalizedText topicName, LocalizedText quizName,
                                    LocalizedText levelName,
                                    int totalQuestions) {
    }

    public record OptionDto(Long id, LocalizedText text) {
    }

    /** Тековното прашање. Не содржи информација кој одговор е точен. */
    public record QuestionViewDto(boolean finished, Long attemptId, Long attemptQuestionId, int index, int total,
                                  LocalizedText topicName, LocalizedText quizName, LocalizedText levelName,
                                  LocalizedText category, LocalizedText text,
                                  List<OptionDto> options, int timeLimitSeconds, long remainingMs, int score) {

        public static QuestionViewDto finished(Long attemptId, int total, int score) {
            return new QuestionViewDto(true, attemptId, null, total, total, null, null, null, null, null,
                    List.of(), 0, 0, score);
        }
    }

    /** optionId е null ако истекло времето. */
    public record AnswerRequest(@NotNull Long attemptQuestionId, Long optionId) {
    }

    public record AnswerResultDto(boolean correct, boolean timedOut, Long correctOptionId, Long selectedOptionId,
                                  int points, int totalScore, LocalizedText explanation, boolean finished) {
    }

    public record ReviewOptionDto(Long id, LocalizedText text, boolean correct) {
    }

    /** refId е id-то со кое се отвора разговор со чатботот за ова прашање. */
    public record ReviewItemDto(Long refId, int index, LocalizedText category, LocalizedText text,
                                List<ReviewOptionDto> options, Long selectedOptionId, boolean correct, int points,
                                LocalizedText explanation) {
    }

    public record AttemptResultDto(Long attemptId, Long topicId, LocalizedText topicName, Long quizId,
                                   String quizSlug, LocalizedText quizName, Long levelId, LocalizedText levelName,
                                   int levelNumber, int correctCount, int total, int percent, int score,
                                   int passPercent, boolean passed, Long nextLevelId, LocalizedText nextLevelName,
                                   boolean nextLevelUnlocked, List<ReviewItemDto> items, long timeSpentSeconds) {
    }
}
