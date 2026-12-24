package mk.znajko.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Играта во живо користи STOMP преку WebSocket.
 * Серверот праќа настани на /topic/game/{pin}; клиентите само слушаат,
 * а акциите (влез, одговор, старт, следно) одат преку REST.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
        // Настаните до ист клиент да пристигнуваат по редот по кој се пратени
        // (на пр. ANSWER_COUNT па QUESTION_RESULT кога сите одговориле).
        registry.setPreservePublishOrder(true);
    }
}
