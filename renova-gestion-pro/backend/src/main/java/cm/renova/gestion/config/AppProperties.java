package cm.renova.gestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String currency, String timezone, Cors cors, Jwt jwt, Seed seed,
                            Stock stock, Documents documents) {

    public record Cors(List<String> allowedOrigins) {
    }

    public record Jwt(String secret, long ttlMinutes) {
    }

    public record Seed(boolean enabled) {
    }

    public record Stock(boolean allowNegative) {
    }

    public record Documents(BigDecimal defaultVatRate) {
    }
}
