package cm.renova.gestion.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.TrainingSession;
import cm.renova.gestion.domain.enums.TrainingStatus;
import java.time.LocalDate;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {
    Optional<TrainingSession> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<TrainingSession> findAllByOrderByStartDateDescIdDesc();
    List<TrainingSession> findByStatus(TrainingStatus status);
    List<TrainingSession> findByCourseIdOrderByStartDateDesc(Long courseId);
    List<TrainingSession> findByStartDateBetweenOrderByStartDateAsc(LocalDate from, LocalDate to);
}
