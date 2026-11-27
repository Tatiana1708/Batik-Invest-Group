package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** DOC-02 : numerotation unique par type et periode, sans reutilisation. */
@Entity
@Table(name = "document_sequences",
        uniqueConstraints = @UniqueConstraint(columnNames = {"doc_type", "seq_year"}))
@Getter
@Setter
@NoArgsConstructor
public class DocumentSequence extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 20)
    private DocumentType docType;

    @Column(name = "seq_year", nullable = false)
    private int year;

    @Column(nullable = false)
    private long lastValue = 0;
}
