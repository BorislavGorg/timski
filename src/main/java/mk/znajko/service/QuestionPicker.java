package mk.znajko.service;

import mk.znajko.model.Question;
import mk.znajko.repository.QuestionRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Избира прашања од банката на едно ниво (на пр. 15 од 50), само од тоа ниво и без повторување во обидот.
 * За самостојно вежбање прво ги зема прашањата што корисникот уште не ги видел,
 * па првите 3 обиди немаат повторени прашања.
 */
@Component
public class QuestionPicker {

    private final QuestionRepository questionRepository;

    public QuestionPicker(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    public List<Question> pickForUser(Long levelId, Long userId, int size) {
        List<Long> unseen = new ArrayList<>(questionRepository.findUnseenIds(levelId, userId));
        Collections.shuffle(unseen);
        List<Long> picked = new ArrayList<>(unseen.subList(0, Math.min(size, unseen.size())));

        // ако ги видел (скоро) сите, дополни случајно од целата банка
        if (picked.size() < size) {
            List<Long> rest = new ArrayList<>(questionRepository.findIdsByLevel(levelId));
            rest.removeAll(picked);
            Collections.shuffle(rest);
            picked.addAll(rest.subList(0, Math.min(size - picked.size(), rest.size())));
        }
        return load(picked);
    }

    /** За игра во живо: случаен избор, исти прашања за сите играчи. */
    public List<Question> pickRandom(Long levelId, int size) {
        List<Long> ids = new ArrayList<>(questionRepository.findIdsByLevel(levelId));
        Collections.shuffle(ids);
        return load(ids.subList(0, Math.min(size, ids.size())));
    }

    /** Ги вчитува прашањата со одговорите и го задржува случајниот редослед. */
    private List<Question> load(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Question> byId = questionRepository.findAllWithOptions(ids).stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        return ids.stream().map(byId::get).toList();
    }
}
