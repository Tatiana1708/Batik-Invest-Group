package cm.renova.gestion.service;

import cm.renova.gestion.domain.enums.UserRole;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Matrice d'acces de principe (3.1 du cahier des charges). Le serveur reste l'autorite :
 * cette matrice sert a l'interface, les controles d'API sont faits cote controleur et service.
 */
@Service
public class PermissionService {

    private static final List<String> MODULES = List.of("dashboard", "parties", "stock", "documents",
            "treasury", "projects", "workshop", "training", "hr", "admin");

    public Map<String, Map<String, Boolean>> matrix(UserRole role) {
        Map<String, Map<String, Boolean>> permissions = new LinkedHashMap<>();
        for (String module : MODULES) {
            permissions.put(module, Map.of("read", canRead(role, module), "write", canWrite(role, module)));
        }
        return permissions;
    }

    public boolean canRead(UserRole role, String module) {
        return switch (module) {
            case "dashboard" -> role != UserRole.ATELIER;
            case "parties" -> true;
            case "stock" -> role != UserRole.RH;
            case "documents" -> role != UserRole.RH;
            case "treasury" -> role == UserRole.ADMIN || role == UserRole.DIRECTION
                    || role == UserRole.COMPTABLE || role == UserRole.COMMERCIAL
                    || role == UserRole.CHEF_CHANTIER;
            case "projects" -> true;
            case "workshop" -> role != UserRole.COMPTABLE && role != UserRole.RH;
            case "training" -> true;
            case "hr" -> role == UserRole.ADMIN || role == UserRole.DIRECTION || role == UserRole.RH;
            case "admin" -> role == UserRole.ADMIN;
            default -> false;
        };
    }

    public boolean canWrite(UserRole role, String module) {
        if (role == UserRole.ADMIN) {
            return true;
        }
        return switch (module) {
            case "parties" -> role == UserRole.COMMERCIAL;
            case "stock" -> role == UserRole.ATELIER || role == UserRole.CHEF_CHANTIER
                    || role == UserRole.COMMERCIAL;
            case "documents" -> role == UserRole.COMMERCIAL || role == UserRole.COMPTABLE;
            case "treasury" -> role == UserRole.COMPTABLE;
            case "projects" -> role == UserRole.CHEF_CHANTIER;
            case "workshop" -> role == UserRole.ATELIER || role == UserRole.CHEF_CHANTIER;
            case "training" -> role == UserRole.RH;
            case "hr" -> role == UserRole.RH;
            case "admin" -> false;
            default -> false;
        };
    }
}
