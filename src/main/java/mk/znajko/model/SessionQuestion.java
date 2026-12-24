package mk.znajko.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Прашање во игра во живо; сите играчи ги добиваат истите прашања. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class SessionQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private GameSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Question question;

    private int orderIndex;

    public SessionQuestion(GameSession session, Question question, int orderIndex) {
        this.session = session;
        this.question = question;
        this.orderIndex = orderIndex;
    }
}
