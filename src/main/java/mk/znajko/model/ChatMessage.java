package mk.znajko.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Порака во разговор со чатботот. Еден разговор = едно прашање за еден играч,
 * а го препознаваме по conversationKey (на пр. "attempt-q:42" или "player:7:sq:13").
 */
@Entity
@Table(indexes = @Index(columnList = "conversationKey"))
@Getter
@Setter
@NoArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String conversationKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ChatRole role;

    @Column(nullable = false, length = 8000)
    private String content;

    private Instant createdAt = Instant.now();

    public ChatMessage(String conversationKey, ChatRole role, String content) {
        this.conversationKey = conversationKey;
        this.role = role;
        this.content = content;
    }
}
