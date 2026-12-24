package mk.znajko.repository;

import mk.znajko.model.SessionQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SessionQuestionRepository extends JpaRepository<SessionQuestion, Long> {

    @Query("""
            select sq from SessionQuestion sq
            join fetch sq.question q
            where sq.session.id = :sessionId
            order by sq.orderIndex
            """)
    List<SessionQuestion> findBySessionWithQuestion(@Param("sessionId") Long sessionId);
}
