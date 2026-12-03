package by.bsu.bioinfo.job.repository;

import by.bsu.bioinfo.job.domain.Experiment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExperimentRepository extends JpaRepository<Experiment, UUID> {

    Page<Experiment> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Optional<Experiment> findByIdAndUserId(UUID id, UUID userId);
}
