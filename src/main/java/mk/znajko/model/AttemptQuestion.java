package mk.znajko.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Прашање избрано за конкретен обид, со одговорот на корисникот. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class AttemptQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private QuizAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Question question;

    private int orderIndex;

    /** Кога прашањето е прикажано (за пресметка на времето). */
    private Instant shownAt;
    private Instant answeredAt;

    @ManyToOne(fetch = FetchType.LAZY)
    private AnswerOption selectedOption;

    private boolean correct;
    private int points;

    public AttemptQuestion(QuizAttempt attempt, Question question, int orderIndex) {
        this.attempt = attempt;
        this.question = question;
        this.orderIndex = orderIndex;
    }

    public boolean isAnswered() {
        return answeredAt != null;
    }
}
