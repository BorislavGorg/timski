package mk.znajko.repository;

import mk.znajko.model.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    /** За секое ниво: најдобриот процент точни одговори на корисникот. [levelId, bestPercent] */
    @Query("""
            select a.level.id, max(a.correctCount * 100 / a.totalQuestions)
            from QuizAttempt a
            where a.user.id = :userId
              and a.status = mk.znajko.model.AttemptStatus.FINISHED
              and a.totalQuestions > 0
            group by a.level.id
            """)
    List<Object[]> findBestPercentPerLevel(@Param("userId") Long userId);
}
