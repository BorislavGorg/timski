package mk.znajko.repository;

import mk.znajko.model.ChatMessage;
import mk.znajko.model.ChatRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByConversationKeyOrderByIdAsc(String conversationKey);

    long countByConversationKeyAndRole(String conversationKey, ChatRole role);
}
