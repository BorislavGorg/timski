package mk.znajko.i18n;

import org.springframework.context.i18n.LocaleContextHolder;

import java.util.Locale;

/** Јазиците што ги поддржува апликацијата. Македонскиот е основен. */
public enum Lang {
    MK, EN;

    /** Ознаката што ја користат фронтендот, базата и заглавието Accept-Language ("mk", "en"). */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Locale locale() {
        return Locale.forLanguageTag(code());
    }

    /** Јазикот на тековното барање (од Accept-Language, види {@link I18nConfig}). */
    public static Lang current() {
        return EN.code().equals(LocaleContextHolder.getLocale().getLanguage()) ? EN : MK;
    }
}
