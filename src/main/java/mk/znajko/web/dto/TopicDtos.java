package mk.znajko.web.dto;

import mk.znajko.i18n.LocalizedText;

import java.util.List;

public final class TopicDtos {

    private TopicDtos() {
    }

    /** Курс со неговите квизови; area е областа за филтрирање во каталогот. */
    public record TopicDto(Long id, String slug, String area, LocalizedText name, LocalizedText description,
                           String icon, List<QuizDto> quizzes) {
    }

    /** Квиз во курсот, со точно онолку нивоа колку што има во seed/catalog.json (3). */
    public record QuizDto(Long id, String slug, LocalizedText name, LocalizedText description, String icon,
                          List<LevelDto> levels) {
    }

    /**
     * @param questionCount колку прашања има банката на нивото (50)
     * @param quizQuestions колку од нив се избираат случајно за еден обид (15)
     * @param unlocked      дали корисникот може да го игра нивото
     * @param bestPercent   најдобар резултат во проценти (null ако уште не играл)
     */
    public record LevelDto(Long id, int number, LocalizedText name, long questionCount, int quizQuestions,
                           int timeLimitSeconds,
                           int passPercent, boolean unlocked, boolean passed, Integer bestPercent) {
    }
}
