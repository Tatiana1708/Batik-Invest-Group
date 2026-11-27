package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.ServiceOffer;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceOfferRepository extends JpaRepository<ServiceOffer, Long> {

    Optional<ServiceOffer> findBySlugAndPublishedTrue(String slug);

    Optional<ServiceOffer> findBySlug(String slug);

    List<ServiceOffer> findByPublishedTrueOrderByDisplayOrderAscTitleAsc();

    List<ServiceOffer> findAllByOrderByDisplayOrderAscTitleAsc();

    long countByPublishedTrue();

    List<ServiceOffer> findByCategoryAndPublishedTrue(ServiceCategory category);
}
