package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.RequestNote;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestNoteRepository extends JpaRepository<RequestNote, Long> {

    List<RequestNote> findByRequestIdOrderByCreatedAtDesc(Long requestId);
}
