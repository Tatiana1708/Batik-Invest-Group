package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.TreasuryAccount;
import java.util.List;

public interface TreasuryAccountRepository extends JpaRepository<TreasuryAccount, Long> {
    List<TreasuryAccount> findByActiveTrueOrderByNameAsc();
    List<TreasuryAccount> findAllByOrderByNameAsc();
}
