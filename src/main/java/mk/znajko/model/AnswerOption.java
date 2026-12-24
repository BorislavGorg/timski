package mk.znajko.model;

import jakarta.persistence.*;
import mk.znajko.i18n.LocalizedText;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class AnswerOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Question question;

    @Column(nullable = false, length = 500)
    private String text;

    @Column(length = 500)
    private String textEn;

    private boolean correct;

    public AnswerOption(String text, String textEn, boolean correct) {
        this.text = text;
        this.textEn = textEn;
        this.correct = correct;
    }

    public LocalizedText localizedText() {
        return LocalizedText.of(text, textEn);
    }
}
