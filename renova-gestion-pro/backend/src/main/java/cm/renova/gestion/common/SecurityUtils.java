package cm.renova.gestion.common;

import cm.renova.gestion.domain.AppUser;
import cm.renova.gestion.domain.enums.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Acces a l'utilisateur authentifie (controle serveur, ADM-02). */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AppUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUser user)) {
            throw ApiException.unauthorized("Session absente ou expiree.");
        }
        return user;
    }

    public static String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            return "systeme";
        }
        return authentication.getName();
    }

    public static UserRole currentRole() {
        return currentUser().getRole();
    }

    /** Refus par defaut : seuls les roles explicitement listes passent (ADM-02). */
    public static void requireAnyRole(UserRole... roles) {
        UserRole current = currentRole();
        for (UserRole role : roles) {
            if (role == current) {
                return;
            }
        }
        throw ApiException.forbidden("Action reservee aux profils : " + join(roles) + ".");
    }

    public static boolean hasAnyRole(UserRole... roles) {
        UserRole current = currentRole();
        for (UserRole role : roles) {
            if (role == current) {
                return true;
            }
        }
        return false;
    }

    private static String join(UserRole[] roles) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < roles.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(roles[i].name());
        }
        return builder.toString();
    }
}
