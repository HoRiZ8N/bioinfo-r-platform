package by.bsu.bioinfo.job.repository;

import by.bsu.bioinfo.job.domain.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {

    @Query("""
            select j from Job j
            where j.userId = :userId
              and (:taskId is null or j.taskId = :taskId)
              and j.experimentId is null
            order by j.createdAt desc
            """)
    Page<Job> findStandalone(@Param("userId") UUID userId, @Param("taskId") String taskId, Pageable pageable);

    List<Job> findByExperimentIdOrderByCreatedAtAsc(UUID experimentId);

    Optional<Job> findByIdAndUserId(UUID id, UUID userId);

    @Query("select j.taskId, j.status, count(j) from Job j where j.userId = :userId group by j.taskId, j.status")
    List<Object[]> countByTaskAndStatus(@Param("userId") UUID userId);
}
