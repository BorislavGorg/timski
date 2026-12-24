package mk.znajko.i18n;

import mk.znajko.avatar.AvatarService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Речниците на фронтендот (js/i18n/mk.js и en.js) и врската меѓу фронтендот и бекендот.
 * Ако додадеш текст само на едниот јазик или го напишеш директно во страната, паѓа овој тест.
 */
class FrontendI18nTest {

    /** Еден запис: 'клуч': 'текст', "текст" или { one: '...', other: '...' }. */
    private static final Pattern ENTRY = Pattern.compile("^\\s*'([\\w.-]+)':\\s*(.+?),?\\s*$");
    private static final Pattern PARAM = Pattern.compile("\\{([a-zA-Z]+)}");
    private static final Pattern CYRILLIC = Pattern.compile("\\p{IsCyrillic}");
    private static final Pattern USED_KEY = Pattern.compile("\\bt\\('([\\w.-]+)'|data-i18n(?:-[a-z-]+)?=\"([\\w.-]+)\"");

    @Test
    void dictionariesHaveTheSameKeysAndParameters() throws IOException {
        Map<String, String> mk = dictionary("mk");
        Map<String, String> en = dictionary("en");

        assertThat(mk).hasSizeGreaterThan(250);
        assertThat(en.keySet()).containsExactlyInAnyOrderElementsOf(mk.keySet());
        mk.forEach((key, text) -> assertThat(params(en.get(key))).as("параметри во '%s'", key).isEqualTo(params(text)));
    }

    @Test
    void englishDictionaryHasNoMacedonianText() throws IOException {
        dictionary("en").forEach((key, text) ->
                assertThat(CYRILLIC.matcher(text).find()).as("'%s': %s", key, text).isFalse());
    }

    @Test
    void everyKeyUsedInThePagesExists() throws IOException {
        Set<String> known = dictionary("mk").keySet();
        Map<String, String> missing = new TreeMap<>();
        int used = 0;
        for (Resource file : pagesAndScripts()) {
            Matcher m = USED_KEY.matcher(text(file));
            while (m.find()) {
                String key = m.group(1) != null ? m.group(1) : m.group(2);
                used++;
                // t('theme.' + choice): клучот се составува, па мора да постои барем еден со тој почеток
                boolean exists = key.endsWith(".") ? known.stream().anyMatch(k -> k.startsWith(key)) : known.contains(key);
                if (!exists) {
                    missing.put(key, file.getFilename());
                }
            }
        }
        assertThat(used).isGreaterThan(250);
        assertThat(missing).isEmpty();
    }

    @Test
    void pagesHaveNoTextOutsideTheDictionaries() throws IOException {
        List<String> hardcoded = new ArrayList<>();
        for (Resource file : pagesAndScripts()) {
            String code = text(file)
                    .replaceAll("(?s)<!--.*?-->", "")
                    .replaceAll("(?s)/\\*.*?\\*/", "")
                    .replaceAll("(?m)(^|\\s)//.*$", "");
            for (String line : code.split("\n")) {
                // насловот се заменува со преведен, јазикот секогаш се пишува на самиот јазик,
                // а пораките во конзолата се за програмерите
                boolean allowed = line.contains("<title>Знајко</title>") || line.contains("'Македонски'")
                        || line.contains("console.");
                if (!allowed && CYRILLIC.matcher(line).find()) {
                    hardcoded.add(file.getFilename() + ": " + line.trim());
                }
            }
        }
        assertThat(hardcoded).isEmpty();
    }

    @Test
    void serverMessagesHaveBothLanguages() throws IOException {
        Properties mk = properties("i18n/messages.properties");
        Properties en = properties("i18n/messages_en.properties");
        assertThat(mk).hasSizeGreaterThan(40);
        assertThat(en.stringPropertyNames()).containsExactlyInAnyOrderElementsOf(mk.stringPropertyNames());
        for (String key : en.stringPropertyNames()) {
            assertThat(en.getProperty(key)).as(key).isNotBlank().doesNotContainPattern(CYRILLIC);
            assertThat(mk.getProperty(key)).as(key).containsPattern(CYRILLIC);
        }
    }

    @Test
    void avatarListIsTheSameInFrontendAndBackend() throws IOException {
        String js = text(new ClassPathResource("static/js/avatar.js"));
        Matcher list = Pattern.compile("(?s)const AVATARS = \\[(.*?)]").matcher(js);
        assertThat(list.find()).isTrue();
        List<String> names = Pattern.compile("'(\\w+)'").matcher(list.group(1)).results().map(r -> r.group(1)).toList();

        assertThat(names).isEqualTo(AvatarService.PRESETS).hasSize(15).doesNotHaveDuplicates();
        assertThat(js).contains("const DEFAULT_AVATAR = '" + AvatarService.DEFAULT + "'");

        Set<String> drawings = new HashSet<>();
        Map<String, String> mk = dictionary("mk");
        for (String name : names) {
            ClassPathResource svg = new ClassPathResource("static/img/avatars/" + name + ".svg");
            assertThat(svg.exists()).as("слика за %s", name).isTrue();
            assertThat(drawings.add(text(svg))).as("%s е различна од другите", name).isTrue();
            assertThat(mk).as("име на %s", name).containsKey("avatar.name." + name);
        }
    }

    // ------------------------------------------------------------------ помошни

    private static Map<String, String> dictionary(String lang) throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        for (String line : text(new ClassPathResource("static/js/i18n/" + lang + ".js")).split("\n")) {
            Matcher m = ENTRY.matcher(line);
            if (m.matches()) {
                assertThat(entries.put(m.group(1), m.group(2))).as("%s.js: повторен клуч %s", lang, m.group(1)).isNull();
            } else {
                assertThat(line.trim()).as("%s.js: непознат ред", lang).matches("|//.*|\\(window\\.ZNAJKO_TEXTS.*|};?");
            }
        }
        return entries;
    }

    private static Set<String> params(String text) {
        Set<String> names = new TreeSet<>();
        PARAM.matcher(text).results().forEach(r -> names.add(r.group(1)));
        return names;
    }

    private static List<Resource> pagesAndScripts() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        List<Resource> files = new ArrayList<>(List.of(resolver.getResources("classpath:/static/*.html")));
        files.addAll(List.of(resolver.getResources("classpath:/static/js/*.js")));
        assertThat(files).hasSizeGreaterThan(10);
        return files;
    }

    private static String text(Resource resource) throws IOException {
        return resource.getContentAsString(StandardCharsets.UTF_8).replace("\r", "");
    }

    private static Properties properties(String path) throws IOException {
        Properties properties = new Properties();
        properties.load(new java.io.StringReader(text(new ClassPathResource(path))));
        return properties;
    }
}
