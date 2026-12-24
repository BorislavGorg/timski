package mk.znajko.model;

import jakarta.persistence.*;
import mk.znajko.i18n.LocalizedText;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Ниво во рамки на квиз (1 = Почетно, 2 = Средно, 3 = Напредно). */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_level_quiz_number", columnNames = {"quiz_id", "number"}))
@Getter
@Setter
@NoArgsConstructor
public class Level {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Quiz quiz;

    /** Реден број на нивото: 1, 2, 3... */
    @Column(nullable = false)
    private int number;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 50)
    private String nameEn;

    /** Колку проценти точни одговори треба за да се отклучи следното ниво. */
    private int passPercent = 70;

    /** Време за одговор по прашање, во секунди. */
    private int timeLimitSeconds = 20;

    public LocalizedText nameText() {
        return LocalizedText.of(name, nameEn);
    }

    /** Курсот на кој припаѓа квизот на ова ниво. */
    public Topic getTopic() {
        return quiz.getTopic();
    }
}
