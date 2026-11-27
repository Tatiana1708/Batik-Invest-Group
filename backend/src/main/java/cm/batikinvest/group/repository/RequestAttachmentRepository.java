package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.RequestAttachment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestAttachmentRepository extends JpaRepository<RequestAttachment, Long> {

    List<RequestAttachment> findByRequestIdOrderByCreatedAtAsc(Long requestId);

    Optional<RequestAttachment> findByIdAndRequestId(Long id, Long requestId);

    long countByRequestId(Long requestId);
}
