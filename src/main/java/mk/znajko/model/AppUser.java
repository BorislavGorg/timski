package mk.znajko.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role = Role.USER;

    private Instant createdAt = Instant.now();

    /** Аватар: клуч на готов аватар ("fox") или "upload:{id}" за своја слика. Види AvatarService. */
    @Column(length = 64)
    private String avatar;

    /** Избран јазик ("mk" или "en"); null ако корисникот уште не избрал. */
    @Column(length = 5)
    private String language;

    /** Избрана тема ("light", "dark" или "system"); null ако корисникот уште не избрал. */
    @Column(length = 10)
    private String theme;

    public AppUser(String username, String passwordHash, Role role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }
}
