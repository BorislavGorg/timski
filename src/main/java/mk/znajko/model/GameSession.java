package mk.znajko.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Игра во живо: домаќинот ја стартува, играчите влегуваат со PIN. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 6)
    private String pin;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AppUser host;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Level level;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GameStatus status = GameStatus.LOBBY;

    private Instant createdAt = Instant.now();
    private Instant startedAt;
    private Instant finishedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<SessionQuestion> questions = new ArrayList<>();
}
