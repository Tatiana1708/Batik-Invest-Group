package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.DocumentStatus;
import cm.renova.gestion.domain.enums.DocumentType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-01 a DOC-07 : document commercial unique partageant numero, lignes, taxes et statuts.
 * Un document emis n'est jamais efface ; l'annulation conserve la trace (status CANCELLED).
 */
@Entity
@Table(name = "commercial_documents")
@Getter
@Setter
@NoArgsConstructor
public class CommercialDocument extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentType type;

    /** Numero attribue a l'emission : un brouillon n'en consomme pas (DOC-02). */
    @Column(unique = true, length = 40)
    private String number;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "party_id")
    private Party party;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DocumentStatus status = DocumentStatus.DRAFT;

    @Column(nullable = false)
    private LocalDate issueDate = LocalDate.now();

    private LocalDate dueDate;

    private LocalDate validUntil;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal globalDiscountRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal taxTotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(length = 1000)
    private String notes;

    @Column(length = 300)
    private String cancelReason;

    @Column(length = 80)
    private String externalReference;

    /** Verrou d'idempotence : evite un double mouvement de stock (4. Parcours transverses). */
    @Column(nullable = false)
    private boolean stockApplied = false;

    /** Une facture de vente comptoir sort le stock a l'emission (STK-07). */
    @Column(nullable = false)
    private boolean stockImpact = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_document_id")
    private CommercialDocument sourceDocument;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<DocumentLine> lines = new ArrayList<>();

    public void addLine(DocumentLine line) {
        line.setDocument(this);
        line.setPosition(lines.size());
        lines.add(line);
    }

    public void clearLines() {
        lines.clear();
    }
}
