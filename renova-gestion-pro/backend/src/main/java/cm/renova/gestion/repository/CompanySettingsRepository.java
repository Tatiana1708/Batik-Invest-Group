package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.CompanySettings;

public interface CompanySettingsRepository extends JpaRepository<CompanySettings, Long> {
}
