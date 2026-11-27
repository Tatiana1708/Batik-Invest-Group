package cm.renova.gestion.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import cm.renova.gestion.domain.DocumentSequence;
import cm.renova.gestion.domain.enums.DocumentType;
import java.util.Optional;

public interface DocumentSequenceRepository extends JpaRepository<DocumentSequence, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from DocumentSequence s where s.docType = :docType and s.year = :year")
    Optional<DocumentSequence> findForUpdate(@Param("docType") DocumentType docType, @Param("year") int year);

    Optional<DocumentSequence> findByDocTypeAndYear(DocumentType docType, int year);
}
