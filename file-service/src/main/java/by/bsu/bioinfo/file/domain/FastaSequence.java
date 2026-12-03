package by.bsu.bioinfo.file.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "fasta_sequences")
public class FastaSequence {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "fasta_sequences_seq")
    @SequenceGenerator(name = "fasta_sequences_seq", sequenceName = "fasta_sequences_seq", allocationSize = 500)
    private Long id;

    @Column(name = "dataset_id", nullable = false)
    private UUID datasetId;

    @Column(name = "seq_id", nullable = false)
    private String seqId;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private long length;

    protected FastaSequence() {
    }

    public FastaSequence(UUID datasetId, String seqId, String description, long length) {
        this.datasetId = datasetId;
        this.seqId = seqId;
        this.description = description;
        this.length = length;
    }

    public String getSeqId() {
        return seqId;
    }

    public String getDescription() {
        return description;
    }

    public long getLength() {
        return length;
    }
}
