package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.config.AppProperties;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Stockage disque des pieces jointes, hors base de donnees. */
@Service
public class AttachmentStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path root;
    private final AppProperties properties;

    public AttachmentStorageService(AppProperties properties) {
        this.properties = properties;
        this.root = Paths.get(properties.getStorage().getAttachmentsDir()).toAbsolutePath().normalize();
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("EMPTY_FILE", "Le fichier transmis est vide.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    "Chaque piece jointe est limitee a 5 Mo.", List.of());
        }
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        if (!properties.getForms().getAllowedContentTypes().contains(contentType)) {
            throw ApiException.badRequest("UNSUPPORTED_FILE_TYPE",
                    "Formats acceptes : images JPEG, PNG, WEBP ou document PDF.");
        }
        String storedName = UUID.randomUUID().toString().replace("-", "") + extension(contentType);
        try {
            Files.createDirectories(root);
            Path target = root.resolve(storedName).normalize();
            if (!target.startsWith(root)) {
                throw ApiException.badRequest("INVALID_PATH", "Nom de fichier invalide.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_ERROR",
                    "Impossible d'enregistrer la piece jointe.", List.of());
        }
        return new StoredFile(storedName, sanitize(file.getOriginalFilename()), contentType, file.getSize());
    }

    public Resource load(String storedName) {
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root) || !Files.exists(target)) {
            throw ApiException.notFound("Piece jointe introuvable.");
        }
        try {
            return new UrlResource(target.toUri());
        } catch (MalformedURLException ex) {
            throw ApiException.notFound("Piece jointe introuvable.");
        }
    }

    private String extension(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> ".bin";
        };
    }

    private String sanitize(String original) {
        if (original == null || original.isBlank()) {
            return "piece-jointe";
        }
        String name = original.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[\\r\\n\\t]", "").trim();
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    public record StoredFile(String storedName, String fileName, String contentType, long sizeBytes) {
    }
}
