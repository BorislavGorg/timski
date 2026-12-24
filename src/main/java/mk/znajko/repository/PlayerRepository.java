package mk.znajko.repository;

import mk.znajko.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    List<Player> findBySessionIdOrderByScoreDescJoinedAtAsc(Long sessionId);

    List<Player> findBySessionIdOrderByJoinedAtAsc(Long sessionId);

    boolean existsByAvatar(String avatar);

    boolean existsBySessionIdAndNicknameIgnoreCase(Long sessionId, String nickname);
}
