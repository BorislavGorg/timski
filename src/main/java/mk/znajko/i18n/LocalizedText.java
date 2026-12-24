package mk.znajko.i18n;

/**
 * Текст од содржината (курс, квиз, прашање, одговор...) на двата јазика.
 * API-то секогаш ги враќа двата, па фронтендот го менува јазикот веднаш, без ново барање,
 * а во игра во живо секој играч го гледа истото прашање на својот јазик.
 */
public record LocalizedText(String mk, String en) {

    /** Ако нема превод, на англиски се прикажува македонскиот текст. */
    public static LocalizedText of(String mk, String en) {
        if (mk == null) {
            return null;
        }
        return new LocalizedText(mk, en == null || en.isBlank() ? mk : en);
    }

    public String in(Lang lang) {
        return lang == Lang.EN ? en : mk;
    }

    /** Ги спојува двата текста на секој јазик, на пр. "Спорт · Фудбал" / "Sport · Football". */
    public LocalizedText join(String separator, LocalizedText other) {
        return new LocalizedText(mk + separator + other.mk, en + separator + other.en);
    }
}
