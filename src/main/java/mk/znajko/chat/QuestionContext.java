package mk.znajko.chat;

import mk.znajko.i18n.Lang;
import mk.znajko.i18n.LocalizedText;
import mk.znajko.model.AnswerOption;
import mk.znajko.model.Question;

import java.util.List;

/**
 * Сè што чатботот треба да знае за едно прашање, како обични стрингови на јазикот на играчот
 * (за повикот до AI да не зависи од отворена трансакција кон базата).
 *
 * @param conversationKey клуч на разговорот, единствен по играч и прашање
 * @param lang            јазикот на кој играчот го гледа прашањето; на него одговара и чатботот
 * @param selectedAnswer  одговорот на играчот, или null ако не одговорил навреме
 */
public record QuestionContext(String conversationKey, Lang lang, String topic, String level, String category,
                              String question, List<String> options, String correctAnswer,
                              String selectedAnswer, boolean correct, String explanation) {

    /** Јазикот е оној од тековното барање. */
    public static QuestionContext of(String conversationKey, Question q, AnswerOption selected, boolean correct) {
        Lang lang = Lang.current();
        return new QuestionContext(conversationKey,
                lang,
                q.getLevel().getQuiz().displayName().in(lang),
                q.getLevel().nameText().in(lang),
                in(q.categoryText(), lang),
                q.questionText().in(lang),
                q.getOptions().stream().map(o -> o.localizedText().in(lang)).toList(),
                q.correctOption().localizedText().in(lang),
                selected == null ? null : selected.localizedText().in(lang),
                correct,
                in(q.explanationText(), lang));
    }

    private static String in(LocalizedText text, Lang lang) {
        return text == null ? null : text.in(lang);
    }
}
