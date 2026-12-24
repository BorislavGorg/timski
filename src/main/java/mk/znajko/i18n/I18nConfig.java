package mk.znajko.i18n;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;

/**
 * Јазикот на секое барање се чита од Accept-Language (фронтендот го праќа избраниот јазик).
 * Пораките се во resources/i18n/messages.properties (македонски) и messages_en.properties.
 */
@Configuration
public class I18nConfig {

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setSupportedLocales(List.of(Lang.MK.locale(), Lang.EN.locale()));
        resolver.setDefaultLocale(Lang.MK.locale());
        return resolver;
    }
}
