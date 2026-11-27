package cm.renova.gestion.service;

import cm.renova.gestion.config.AppProperties;
import cm.renova.gestion.domain.CompanySettings;
import cm.renova.gestion.repository.CompanySettingsRepository;
import cm.renova.gestion.web.dto.AdminDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ADM-04 : parametres d'entreprise, devise, TVA et mentions. */
@Service
@RequiredArgsConstructor
public class SettingsService {

    private final CompanySettingsRepository repository;
    private final AppProperties properties;
    private final AuditService auditService;

    @Transactional
    public CompanySettings current() {
        return repository.findAll().stream().findFirst().orElseGet(() -> {
            CompanySettings settings = new CompanySettings();
            settings.setCurrency(properties.currency());
            settings.setDefaultVatRate(properties.documents().defaultVatRate());
            return repository.save(settings);
        });
    }

    @Transactional(readOnly = true)
    public AdminDtos.SettingsDto get() {
        return toDto(current());
    }

    @Transactional
    public AdminDtos.SettingsDto update(AdminDtos.UpdateSettingsRequest request) {
        CompanySettings settings = current();
        settings.setCompanyName(request.companyName());
        settings.setAddress(request.address());
        settings.setPhone(request.phone());
        settings.setEmail(request.email());
        settings.setTaxId(request.taxId());
        if (request.currency() != null && !request.currency().isBlank()) {
            settings.setCurrency(request.currency().toUpperCase());
        }
        if (request.defaultVatRate() != null) {
            settings.setDefaultVatRate(request.defaultVatRate());
        }
        settings.setVatEnabled(request.vatEnabled());
        settings.setInvoiceFooter(request.invoiceFooter());
        settings.setBankDetails(request.bankDetails());
        repository.save(settings);
        auditService.log("PARAMETRES_MODIFIES", "CompanySettings", settings.getId(),
                "Devise " + settings.getCurrency() + ", TVA par defaut " + settings.getDefaultVatRate());
        return toDto(settings);
    }

    public AdminDtos.SettingsDto toDto(CompanySettings settings) {
        return new AdminDtos.SettingsDto(settings.getId(), settings.getCompanyName(), settings.getAddress(),
                settings.getPhone(), settings.getEmail(), settings.getTaxId(), settings.getCurrency(),
                settings.getDefaultVatRate(), settings.isVatEnabled(), settings.getInvoiceFooter(),
                settings.getBankDetails());
    }
}
