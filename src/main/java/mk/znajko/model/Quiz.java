package mk.znajko.model;

import jakarta.persistence.*;
import mk.znajko.i18n.LocalizedText;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Квиз во рамки на курс (тема), на пр. Спорт → Фудбал.
 * Секој квиз има свои 3 нивоа (Почетно, Средно, Напредно), а секое ниво своја банка од прашања.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_quiz_topic_slug", columnNames = {"topic_id", "slug"}))
@Getter
@Setter
@NoArgsConstructor
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Topic topic;

    /** Краток латиничен клуч, единствен во рамки на курсот, на пр. "football". */
    @Column(nullable = false, length = 50)
    private String slug;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 100)
    private String nameEn;

    @Column(length = 500)
    private String description;

    @Column(length = 500)
    private String descriptionEn;

    /** Име на иконата во фронтендот (js/icons.js), на пр. "ball". */
    @Column(length = 32)
    private String icon;

    private int sortOrder;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number ASC")
    private List<Level> levels = new ArrayList<>();

    public LocalizedText nameText() {
        return LocalizedText.of(name, nameEn);
    }

    public LocalizedText descriptionText() {
        return LocalizedText.of(description, descriptionEn);
    }

    /** На пр. "Спорт · Фудбал" / "Sport · Football". */
    public LocalizedText displayName() {
        return topic.nameText().join(" · ", nameText());
    }
}
