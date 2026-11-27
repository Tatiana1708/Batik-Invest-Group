package cm.batikinvest.group.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String currency = "XAF";
    private String timezone = "Africa/Douala";
    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Seed seed = new Seed();
    private Storage storage = new Storage();
    private Forms forms = new Forms();
    private Requests requests = new Requests();
    private RateLimit rateLimit = new RateLimit();

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:3000");
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "change-me-in-production-batik-invest-group-jwt-secret-key-2026";
        private long ttlMinutes = 480;
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = false;
    }

    @Getter
    @Setter
    public static class Storage {
        private String attachmentsDir = "./storage/attachments";
    }

    @Getter
    @Setter
    public static class Forms {
        private int maxAttachments = 3;
        private List<String> allowedContentTypes = List.of(
                "image/jpeg", "image/png", "image/webp", "application/pdf");
    }

    @Getter
    @Setter
    public static class Requests {
        private int firstResponseSlaHours = 24;
        private int duplicateWindowHours = 48;
    }

    @Getter
    @Setter
    public static class RateLimit {
        private int requestCreationPerHour = 20;
    }
}
