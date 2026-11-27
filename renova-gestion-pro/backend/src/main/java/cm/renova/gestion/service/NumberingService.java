package cm.renova.gestion.service;

import cm.renova.gestion.domain.DocumentSequence;
import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.repository.DocumentSequenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Predicate;

/** DOC-02 : format configurable, sequence par type et annee, jamais reutilisee. */
@Service
@RequiredArgsConstructor
public class NumberingService {

    private final DocumentSequenceRepository repository;

    @Transactional
    public String nextDocumentNumber(DocumentType type, int year) {
        DocumentSequence sequence = repository.findForUpdate(type, year).orElseGet(() -> {
            DocumentSequence created = new DocumentSequence();
            created.setDocType(type);
            created.setYear(year);
            created.setLastValue(0);
            return repository.save(created);
        });
        sequence.setLastValue(sequence.getLastValue() + 1);
        repository.save(sequence);
        return prefix(type) + "-" + year + "-" + String.format("%04d", sequence.getLastValue());
    }

    /** Genere une reference libre a partir d'un prefixe, en verifiant l'unicite. */
    public String nextReference(String prefix, int year, Predicate<String> alreadyExists) {
        for (int i = 1; i < 100000; i++) {
            String candidate = prefix + "-" + year + "-" + String.format("%04d", i);
            if (!alreadyExists.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Impossible de generer une reference " + prefix);
    }

    private String prefix(DocumentType type) {
        return switch (type) {
            case DEVIS -> "DEV";
            case FACTURE -> "FAC";
            case RECU -> "REC";
            case BON_COMMANDE -> "BC";
        };
    }
}
