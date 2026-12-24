package mk.znajko.chat;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import mk.znajko.i18n.Lang;
import mk.znajko.i18n.Messages;
import mk.znajko.model.ChatRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Повик до Claude API. Клучот се чита од околината (ANTHROPIC_API_KEY или "ant auth login"),
 * никогаш не е во кодот и никогаш не стигнува до браузерот.
 */
@Component
public class ClaudeTutor {

    private static final Logger log = LoggerFactory.getLogger(ClaudeTutor.class);

    private static final String SYSTEM_PROMPT_MK = """
            Ти си Знајко, пријателски тутор во квиз апликацијата „Знајко“.
            Играчот штотуку одговорил на прашање од квизот. Податоците за прашањето, точниот одговор,
            одговорот на играчот и краткото објаснување од авторите се во блокот <прашање> во првата порака.

            Како да одговараш:
            - Секогаш пишувај на македонски јазик, на кирилица.
            - Биди краток и јасен: најчесто 3 до 6 реченици, освен ако играчот побара подетално.
            - Објасни зошто точниот одговор е точен. Ако играчот згрешил, љубезно објасни зошто неговиот одговор
              не е точен и дај му нешто што ќе му помогне да го запомни точниот одговор.
            - Потпри се на објаснувањето од авторите. Не измислувај факти, бројки и датуми; ако не си сигурен
              за некој детаљ, кажи го тоа отворено.
            - Разговарај само за ова прашање и темата поврзана со него. Ако играчот праша нешто што нема врска
              со квизот, учтиво врати го разговорот на прашањето.
            - Пишувај обичен текст, без Markdown наслови и табели.
            """;

    private static final String SYSTEM_PROMPT_EN = """
            You are Znajko, a friendly tutor in the quiz app "Znajko".
            The player has just answered a quiz question. The question, the correct answer, the player's answer
            and a short explanation from the authors are in the <question> block of the first message.

            How to answer:
            - Always write in English, even if earlier messages in the conversation are in Macedonian.
            - Be short and clear: usually 3 to 6 sentences, unless the player asks for more detail.
            - Explain why the correct answer is correct. If the player got it wrong, kindly explain why their answer
              is not correct and give them something that helps them remember the correct one.
            - Rely on the explanation from the authors. Do not invent facts, numbers or dates; if you are not sure
              about a detail, say so openly.
            - Talk only about this question and the topic it belongs to. If the player asks about something that has
              nothing to do with the quiz, politely bring the conversation back to the question.
            - Write plain text, without Markdown headings or tables.
            """;

    /** Еден ред од претходниот разговор. */
    public record Turn(ChatRole role, String content) {
    }

    /** Кога чатботот не може да одговори (нема клуч, нема интернет...). Пораката е клуч од i18n/messages. */
    public static class TutorUnavailableException extends RuntimeException {
        public TutorUnavailableException(String messageKey) {
            super(messageKey);
        }
    }

    private final boolean enabled;
    private final String model;
    private final BetaOutputConfig.Effort effort;
    private final long maxTokens;
    private final Messages messages;
    private volatile AnthropicClient client;

    public ClaudeTutor(@Value("${app.chatbot.enabled}") boolean enabled,
                       @Value("${app.chatbot.model}") String model,
                       @Value("${app.chatbot.effort}") String effort,
                       @Value("${app.chatbot.max-tokens}") long maxTokens,
                       Messages messages) {
        this.enabled = enabled;
        this.model = model;
        this.effort = BetaOutputConfig.Effort.of(effort.toLowerCase());
        this.maxTokens = maxTokens;
        this.messages = messages;
    }

    /**
     * @param history претходните пораки од разговорот (без контекстот)
     * @return одговорот на чатботот, на јазикот на играчот
     * @throws TutorUnavailableException ако Claude API не е достапно
     */
    public String reply(QuestionContext context, List<Turn> history, String userMessage) {
        if (!enabled) {
            throw new TutorUnavailableException("tutor.disabled");
        }

        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(maxTokens)
                .system(context.lang() == Lang.EN ? SYSTEM_PROMPT_EN : SYSTEM_PROMPT_MK)
                .outputConfig(BetaOutputConfig.builder().effort(effort).build())
                // ако моделот одбие барање, серверот автоматски пробува со соодветен резервен модел
                .fallbacksDefault()
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01);

        // Првата порака од играчот го носи контекстот на прашањето, понатаму само разговорот.
        // Историјата само се надоврзува (не се менува), што е важно за моделите со зачувано размислување.
        boolean first = true;
        for (Turn turn : history) {
            if (turn.role() == ChatRole.USER) {
                params.addUserMessage(first ? withContext(context, turn.content()) : turn.content());
                first = false;
            } else {
                params.addAssistantMessage(turn.content());
            }
        }
        params.addUserMessage(first ? withContext(context, userMessage) : userMessage);

        try {
            BetaMessage response = client().beta().messages().create(params.build());
            if (response.stopReason().filter(BetaStopReason.REFUSAL::equals).isPresent()) {
                return messages.get("tutor.refusal");
            }
            String text = response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(block -> block.text())
                    .collect(Collectors.joining("\n"))
                    .trim();
            return text.isEmpty() ? messages.get("tutor.empty") : text;
        } catch (UnauthorizedException | PermissionDeniedException e) {
            log.warn("Claude API: неважечки клуч или нема пристап ({})", e.getMessage());
            throw new TutorUnavailableException("tutor.notConnected");
        } catch (RateLimitException e) {
            throw new TutorUnavailableException("tutor.busy");
        } catch (AnthropicServiceException e) {
            log.warn("Claude API грешка: {}", e.getMessage());
            throw new TutorUnavailableException("tutor.unavailable");
        } catch (AnthropicIoException e) {
            log.warn("Нема врска до Claude API: {}", e.getMessage());
            throw new TutorUnavailableException("tutor.offline");
        } catch (RuntimeException e) {
            // на пр. нема ANTHROPIC_API_KEY ниту "ant auth login"
            log.warn("Чатботот не е конфигуриран: {}", e.getMessage());
            throw new TutorUnavailableException("tutor.notConnected");
        }
    }

    private AnthropicClient client() {
        AnthropicClient c = client;
        if (c == null) {
            synchronized (this) {
                if (client == null) {
                    client = AnthropicOkHttpClient.fromEnv();
                }
                c = client;
            }
        }
        return c;
    }

    private static String withContext(QuestionContext c, String message) {
        boolean en = c.lang() == Lang.EN;
        StringBuilder sb = new StringBuilder(en ? "<question>\n" : "<прашање>\n");
        sb.append(en ? "Topic: " : "Тема: ").append(c.topic()).append(en ? ", level: " : ", ниво: ").append(c.level());
        if (c.category() != null) {
            sb.append(en ? ", category: " : ", категорија: ").append(c.category());
        }
        sb.append(en ? "\nQuestion: " : "\nПрашање: ").append(c.question())
                .append(en ? "\nAnswer options:\n" : "\nПонудени одговори:\n");
        for (String option : c.options()) {
            sb.append("- ").append(option).append('\n');
        }
        sb.append(en ? "Correct answer: " : "Точен одговор: ").append(c.correctAnswer()).append('\n');
        sb.append(en ? "Player's answer: " : "Одговор на играчот: ");
        if (c.selectedAnswer() == null) {
            sb.append(en ? "did not answer in time" : "не одговори навреме");
        } else {
            String verdict = en ? (c.correct() ? " (correct)" : " (wrong)") : (c.correct() ? " (точно)" : " (неточно)");
            sb.append(c.selectedAnswer()).append(verdict);
        }
        sb.append('\n');
        if (c.explanation() != null && !c.explanation().isBlank()) {
            sb.append(en ? "Explanation from the authors: " : "Објаснување од авторите: ").append(c.explanation())
                    .append('\n');
        }
        sb.append(en ? "</question>\n\nMessage from the player: " : "</прашање>\n\nПорака од играчот: ").append(message);
        return sb.toString();
    }
}
