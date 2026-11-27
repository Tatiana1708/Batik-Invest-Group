package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.SaleOffer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleOfferRepository extends JpaRepository<SaleOffer, Long> {

    Optional<SaleOffer> findByVehicleId(Long vehicleId);

    List<SaleOffer> findAllByOrderByCreatedAtDesc();

    long countByPublishedTrue();

    @Query("""
            select o from SaleOffer o join fetch o.vehicle v
            where o.published = true
              and o.status = cm.batikinvest.group.domain.enums.SaleOfferStatus.DISPONIBLE
              and v.status = cm.batikinvest.group.domain.enums.VehicleStatus.DISPONIBLE
              and (coalesce(cast(:q as string), '') = ''
                   or lower(v.brand) like lower(concat('%', cast(:q as string), '%'))
                   or lower(v.model) like lower(concat('%', cast(:q as string), '%')))
              and (coalesce(cast(:brand as string), '') = ''
                   or lower(v.brand) = lower(cast(:brand as string)))
              and (:fuel is null or v.fuel = :fuel)
              and (:transmission is null or v.transmission = :transmission)
              and (:yearMin is null or v.year >= :yearMin)
              and (:yearMax is null or v.year <= :yearMax)
              and (:priceMin is null or (o.priceOnRequest = false and o.priceAmount >= :priceMin))
              and (:priceMax is null or (o.priceOnRequest = false and o.priceAmount <= :priceMax))
            """)
    Page<SaleOffer> searchPublic(@Param("q") String q,
                                 @Param("brand") String brand,
                                 @Param("fuel") cm.batikinvest.group.domain.enums.FuelType fuel,
                                 @Param("transmission") cm.batikinvest.group.domain.enums.TransmissionType transmission,
                                 @Param("yearMin") Integer yearMin,
                                 @Param("yearMax") Integer yearMax,
                                 @Param("priceMin") java.math.BigDecimal priceMin,
                                 @Param("priceMax") java.math.BigDecimal priceMax,
                                 Pageable pageable);
}
