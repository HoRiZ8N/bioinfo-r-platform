package by.bsu.bioinfo.file.repository;

import by.bsu.bioinfo.file.domain.FastaSequence;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FastaSequenceRepository extends JpaRepository<FastaSequence, Long> {

    @Query("""
            select s from FastaSequence s
            where s.datasetId = :datasetId
              and (lower(s.seqId) like lower(concat(:query, '%')) or lower(s.description) like lower(concat('%', :query, '%')))
            order by s.seqId
            """)
    List<FastaSequence> search(@Param("datasetId") UUID datasetId, @Param("query") String query, Pageable pageable);

    @Modifying
    @Query("delete from FastaSequence s where s.datasetId = :datasetId")
    void deleteByDatasetId(@Param("datasetId") UUID datasetId);
}
