package mk.znajko.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "session_question_id"}))
@Getter
@Setter
@NoArgsConstructor
public class PlayerAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SessionQuestion sessionQuestion;

    @ManyToOne(fetch = FetchType.LAZY)
    private AnswerOption selectedOption;

    private boolean correct;
    private int points;
    private long responseTimeMs;
    private Instant answeredAt = Instant.now();
}
