package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.RentalOffer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RentalOfferRepository extends JpaRepository<RentalOffer, Long> {

    Optional<RentalOffer> findByVehicleId(Long vehicleId);

    List<RentalOffer> findAllByOrderByCreatedAtDesc();

    List<RentalOffer> findByPublishedTrueOrderByCreatedAtDesc();

    long countByPublishedTrue();
}
