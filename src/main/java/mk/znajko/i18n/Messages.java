package mk.znajko.i18n;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** Преведени пораки од i18n/messages*.properties на јазикот на тековното барање. */
@Component
public class Messages {

    private final MessageSource source;

    public Messages(MessageSource source) {
        this.source = source;
    }

    public String get(String key, Object... args) {
        return source.getMessage(key, args.length == 0 ? null : args, key, Lang.current().locale());
    }
}
