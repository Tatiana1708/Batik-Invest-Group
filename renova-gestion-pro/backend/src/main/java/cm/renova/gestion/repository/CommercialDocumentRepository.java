package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import cm.renova.gestion.domain.CommercialDocument;
import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.domain.enums.DocumentStatus;

public interface CommercialDocumentRepository extends JpaRepository<CommercialDocument, Long> {

    Optional<CommercialDocument> findByNumber(String number);

    List<CommercialDocument> findAllByOrderByIssueDateDescIdDesc();

    List<CommercialDocument> findByTypeOrderByIssueDateDescIdDesc(DocumentType type);

    List<CommercialDocument> findByTypeAndStatus(DocumentType type, DocumentStatus status);

    List<CommercialDocument> findByTypeAndStatusIn(DocumentType type, List<DocumentStatus> statuses);

    boolean existsBySourceDocumentIdAndType(Long sourceId, DocumentType type);

    List<CommercialDocument> findBySourceDocumentId(Long sourceId);

    List<CommercialDocument> findByPartyIdOrderByIssueDateDescIdDesc(Long partyId);

    List<CommercialDocument> findByProjectIdAndTypeAndStatusNot(Long projectId, DocumentType type, DocumentStatus status);

    List<CommercialDocument> findByTypeAndStatusInAndDueDateBefore(DocumentType type, List<DocumentStatus> statuses, LocalDate date);

    @Query("select coalesce(sum(d.total), 0) from CommercialDocument d "
            + "where d.type = :type and d.status in :statuses and d.issueDate between :from and :to")
    BigDecimal sumTotal(@Param("type") DocumentType type, @Param("statuses") List<DocumentStatus> statuses,
                        @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select coalesce(sum(d.total), 0) from CommercialDocument d "
            + "where d.project.id = :projectId and d.type = :type and d.status <> :excluded")
    BigDecimal sumByProject(@Param("projectId") Long projectId, @Param("type") DocumentType type,
                            @Param("excluded") DocumentStatus excluded);

    @Query("select coalesce(sum(d.total), 0) from CommercialDocument d "
            + "where d.party.id = :partyId and d.type = :type and d.status in :statuses")
    BigDecimal sumByParty(@Param("partyId") Long partyId, @Param("type") DocumentType type,
                          @Param("statuses") List<DocumentStatus> statuses);

    long countByTypeAndStatus(DocumentType type, DocumentStatus status);
}
