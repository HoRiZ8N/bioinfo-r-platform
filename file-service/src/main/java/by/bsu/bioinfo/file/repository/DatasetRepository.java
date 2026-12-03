package by.bsu.bioinfo.file.repository;

import by.bsu.bioinfo.contracts.DatasetKind;
import by.bsu.bioinfo.file.domain.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DatasetRepository extends JpaRepository<Dataset, UUID> {

    @Query("""
            select d from Dataset d
            where (d.ownerId is null or d.ownerId = :userId)
              and (:kind is null or d.kind = :kind)
            order by d.ownerId nulls first, d.name
            """)
    List<Dataset> findAccessible(@Param("userId") UUID userId, @Param("kind") DatasetKind kind);

    boolean existsByOwnerIdIsNullAndName(String name);
}
