package mk.znajko.model;

import jakarta.persistence.*;
import mk.znajko.i18n.LocalizedText;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Курс (тема), на пр. Спорт, Географија, Македонија. Курсот има повеќе квизови. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Краток латиничен клуч, на пр. "sport". Се користи и за имињата на фајловите со прашања. */
    @Column(nullable = false, unique = true, length = 50)
    private String slug;

    @Column(nullable = false, length = 100)
    private String name;

    /** Англиски превод; null значи дека уште нема превод (тогаш се прикажува македонскиот текст). */
    @Column(length = 100)
    private String nameEn;

    @Column(length = 500)
    private String description;

    @Column(length = 500)
    private String descriptionEn;

    /** Икона: име од js/icons.js (на пр. „cpu“) или емоџи. */
    @Column(length = 16)
    private String icon;

    /** Област за филтрирање во каталогот, на пр. "science"; името го дава фронтендот (клуч area.science). */
    @Column(length = 30)
    private String area;

    private int sortOrder;

    @OneToMany(mappedBy = "topic", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<Quiz> quizzes = new ArrayList<>();

    public LocalizedText nameText() {
        return LocalizedText.of(name, nameEn);
    }

    public LocalizedText descriptionText() {
        return LocalizedText.of(description, descriptionEn);
    }
}
