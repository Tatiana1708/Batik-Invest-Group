package cm.renova.gestion.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Course> findByActiveTrueOrderByTitleAsc();
    List<Course> findAllByOrderByTitleAsc();
}
