package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.Vehicle;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findAllByOrderByCreatedAtDesc();

    long countByStatus(VehicleStatus status);

    List<Vehicle> findByLastVerifiedAtBeforeOrLastVerifiedAtIsNull(LocalDate threshold);

    boolean existsByInternalReference(String internalReference);
}
