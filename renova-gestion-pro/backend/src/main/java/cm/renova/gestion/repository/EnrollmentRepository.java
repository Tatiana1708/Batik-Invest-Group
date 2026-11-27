package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import cm.renova.gestion.domain.Enrollment;
import cm.renova.gestion.domain.enums.EnrollmentStatus;
import java.util.List;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findBySessionIdOrderByLearnerNameAsc(Long sessionId);
    List<Enrollment> findByLearnerNameContainingIgnoreCaseOrderByLearnerNameAsc(String learnerName);

    boolean existsByCertificateNumber(String certificateNumber);

    @Query("select count(e) from Enrollment e where e.session.id = :sessionId and e.status <> :excluded")
    long countActiveBySession(@Param("sessionId") Long sessionId, @Param("excluded") EnrollmentStatus excluded);
}
