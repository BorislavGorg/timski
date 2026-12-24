package mk.znajko.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Играч во игра во живо. Не мора да има корисничка сметка, доволен е прекар. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private GameSession session;

    @Column(nullable = false, length = 20)
    private String nickname;

    /** Аватар на играчот во оваа игра, во ист формат како AppUser.avatar. */
    @Column(length = 64)
    private String avatar;

    /** Таен клуч што го има само браузерот на играчот, за никој друг да не одговара во негово име. */
    @Column(nullable = false, length = 64)
    private String token;

    private int score;

    private Instant joinedAt = Instant.now();
}
