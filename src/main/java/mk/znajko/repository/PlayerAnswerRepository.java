package mk.znajko.repository;

import mk.znajko.model.PlayerAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerAnswerRepository extends JpaRepository<PlayerAnswer, Long> {

    List<PlayerAnswer> findByPlayerId(Long playerId);

    Optional<PlayerAnswer> findByPlayerIdAndSessionQuestionId(Long playerId, Long sessionQuestionId);
}
