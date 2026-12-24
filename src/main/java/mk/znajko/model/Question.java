package mk.znajko.model;

import jakarta.persistence.*;
import mk.znajko.i18n.LocalizedText;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Level level;

    /** Подтема, на пр. "Фудбал" или "Историја". */
    @Column(length = 50)
    private String category;

    @Column(length = 80)
    private String categoryEn;

    @Column(nullable = false, length = 1000)
    private String text;

    @Column(length = 1000)
    private String textEn;

    /** Кратко објаснување што го пишуваат авторите; чатботот се потпира на него. */
    @Column(length = 2000)
    private String explanation;

    @Column(length = 2000)
    private String explanationEn;

    /**
     * Неактивни се прашањата што повеќе ги нема во seed фајловите. Не се бришат, бидејќи
     * старите обиди и игри ги користат, но не се избираат во нови квизови.
     */
    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<AnswerOption> options = new ArrayList<>();

    public LocalizedText categoryText() {
        return LocalizedText.of(category, categoryEn);
    }

    public LocalizedText questionText() {
        return LocalizedText.of(text, textEn);
    }

    public LocalizedText explanationText() {
        return LocalizedText.of(explanation, explanationEn);
    }

    public void addOption(AnswerOption option) {
        option.setQuestion(this);
        options.add(option);
    }

    public AnswerOption correctOption() {
        return options.stream().filter(AnswerOption::isCorrect).findFirst()
                .orElseThrow(() -> new IllegalStateException("Прашањето " + id + " нема точен одговор"));
    }
}
