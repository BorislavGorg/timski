package mk.znajko.repository;

import mk.znajko.model.GameSession;
import mk.znajko.model.GameStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

    Optional<GameSession> findFirstByPinAndStatusInOrderByIdDesc(String pin, Collection<GameStatus> statuses);

    Optional<GameSession> findFirstByPinOrderByIdDesc(String pin);

    boolean existsByPinAndStatusIn(String pin, Collection<GameStatus> statuses);

    /** При рестарт на серверот, игрите што биле во тек повеќе не можат да продолжат. */
    @Modifying
    @Query("update GameSession g set g.status = mk.znajko.model.GameStatus.FINISHED where g.status in :statuses")
    int finishAll(@Param("statuses") Collection<GameStatus> statuses);
}
