package mk.znajko.repository;

import mk.znajko.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Во квизовите учествуваат само активните прашања (види {@link Question#isActive()}). */
public interface QuestionRepository extends JpaRepository<Question, Long> {

    long countByLevelIdAndActiveTrue(Long levelId);

    /** Број на активни прашања по ниво: [levelId, count]. */
    @Query("select q.level.id, count(q) from Question q where q.active = true group by q.level.id")
    List<Object[]> countActivePerLevel();

    @Query("select q.id from Question q where q.level.id = :levelId and q.active = true")
    List<Long> findIdsByLevel(@Param("levelId") Long levelId);

    /** Активни прашања од нивото на кои корисникот уште не одговорил во ниеден обид. */
    @Query("""
            select q.id from Question q
            where q.level.id = :levelId
              and q.active = true
              and q.id not in (
                  select aq.question.id from AttemptQuestion aq
                  where aq.attempt.user.id = :userId
                    and aq.answeredAt is not null)
            """)
    List<Long> findUnseenIds(@Param("levelId") Long levelId, @Param("userId") Long userId);

    /** Ги вчитува прашањата заедно со понудените одговори (без N+1 барања). */
    @Query("select distinct q from Question q left join fetch q.options where q.id in :ids")
    List<Question> findAllWithOptions(@Param("ids") List<Long> ids);

    /** Текстот и местото на секое прашање, за препознавање на seed записите: [id, текст, levelId, active]. */
    @Query("select q.id, q.text, q.level.id, q.active from Question q order by q.id")
    List<Object[]> findIndexForSeeding();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Question q set q.active = false where q.id in :ids")
    void deactivate(@Param("ids") List<Long> ids);

    /** Сите прашања со одговорите (за проверка на целата содржина). */
    @Query("select distinct q from Question q left join fetch q.options")
    List<Question> findAllForSeeding();
}
