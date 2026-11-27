package cm.batikinvest.group.service;

import cm.batikinvest.group.domain.NotificationLog;
import cm.batikinvest.group.domain.enums.NotificationChannel;
import cm.batikinvest.group.domain.enums.NotificationStatus;
import cm.batikinvest.group.repository.NotificationLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aucun fournisseur SMTP/SMS n'est branche dans le MVP : chaque envoi est trace
 * en mode SIMULEE. Un echec d'envoi est journalise (ECHEC) sans jamais annuler
 * l'enregistrement de la demande (REC-11).
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationLogRepository repository;

    public NotificationService(NotificationLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyClient(String recipient, String template, String reference) {
        send(NotificationChannel.EMAIL, recipient, template, reference);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyInternal(String template, String reference) {
        send(NotificationChannel.INTERNE, "equipe@batikinvest.cm", template, reference);
    }

    private void send(NotificationChannel channel, String recipient, String template, String reference) {
        NotificationLog entry = new NotificationLog();
        entry.setChannel(channel);
        entry.setTemplate(template);
        entry.setRequestReference(reference);
        if (recipient == null || recipient.isBlank()) {
            entry.setRecipient("(absent)");
            entry.setStatus(NotificationStatus.ECHEC);
            entry.setErrorMessage("Aucun destinataire disponible pour ce canal.");
        } else {
            entry.setRecipient(recipient);
            entry.setStatus(NotificationStatus.SIMULEE);
        }
        try {
            repository.save(entry);
        } catch (RuntimeException ex) {
            log.error("Echec de journalisation de la notification {} pour {}", template, reference, ex);
        }
    }
}
