package mk.znajko.service;

import mk.znajko.model.AnswerOption;
import mk.znajko.model.Question;
import mk.znajko.web.dto.QuizDtos.OptionDto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;

/** Правила заеднички за соло квизот и играта во живо. */
public final class QuizRules {

    /** Мала толеранција за доцнење на мрежата. */
    public static final long GRACE_MS = 1500;

    private QuizRules() {
    }

    /**
     * Точен одговор носи од maxPoints (веднаш) до maxPoints/2 (во последната секунда).
     * Неточен или задоцнет одговор носи 0.
     */
    public static int points(boolean correct, long elapsedMs, long limitMs, int maxPoints) {
        if (!correct) {
            return 0;
        }
        double ratio = Math.min(1.0, Math.max(0.0, (double) elapsedMs / limitMs));
        return (int) Math.round(maxPoints * (1.0 - ratio / 2.0));
    }

    /**
     * Ги меша понудените одговори. Со ист seed (id-то на прашањето во обидот) редоследот е ист,
     * па refresh на страницата не ги разместува одговорите, а секој нов обид има свој редослед.
     * <p>
     * Seed-от прво се меша со SplittableRandom: java.util.Random за соседни seed-ови (501, 502...)
     * дава речиси ист прв случаен број, па точниот одговор би стоел на иста позиција со часови.
     */
    public static List<OptionDto> shuffledOptions(Question question, long seed) {
        List<AnswerOption> options = new ArrayList<>(question.getOptions());
        Collections.shuffle(options, new Random(new SplittableRandom(seed).nextLong()));
        return options.stream().map(o -> new OptionDto(o.getId(), o.localizedText())).toList();
    }
}
