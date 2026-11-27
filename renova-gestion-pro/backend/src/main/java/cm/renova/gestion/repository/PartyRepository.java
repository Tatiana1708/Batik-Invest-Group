package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.Party;
import cm.renova.gestion.domain.enums.PartyType;
import java.util.List;
import java.util.Optional;

public interface PartyRepository extends JpaRepository<Party, Long> {
    Optional<Party> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Party> findByTypeOrderByNameAsc(PartyType type);
    List<Party> findAllByOrderByNameAsc();
    List<Party> findByNameContainingIgnoreCaseOrCodeContainingIgnoreCase(String name, String code);
    List<Party> findByTypeAndNameContainingIgnoreCaseOrderByNameAsc(PartyType type, String name);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndPhone(String name, String phone);
}
