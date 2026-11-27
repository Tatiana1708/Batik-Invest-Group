package cm.batikinvest.group.service;

import cm.batikinvest.group.config.AppProperties;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.repository.CustomerRequestRepository;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/** Reference lisible et unique, par exemple BIG-SRV-20261126-7K4M. */
@Component
public class ReferenceGenerator {

    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final CustomerRequestRepository requestRepository;
    private final AppProperties properties;
    private final SecureRandom random = new SecureRandom();

    public ReferenceGenerator(CustomerRequestRepository requestRepository, AppProperties properties) {
        this.requestRepository = requestRepository;
        this.properties = properties;
    }

    public String next(RequestType type) {
        String date = LocalDate.now(ZoneId.of(properties.getTimezone())).format(DATE);
        for (int attempt = 0; attempt < 20; attempt++) {
            String reference = "BIG-" + type.referencePrefix() + "-" + date + "-" + suffix();
            if (!requestRepository.existsByReference(reference)) {
                return reference;
            }
        }
        throw new IllegalStateException("Impossible de generer une reference unique");
    }

    private String suffix() {
        StringBuilder builder = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            builder.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return builder.toString();
    }
}
