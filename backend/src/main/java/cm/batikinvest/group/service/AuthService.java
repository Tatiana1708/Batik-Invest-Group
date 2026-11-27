package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.common.SecurityUtils;
import cm.batikinvest.group.config.JwtService;
import cm.batikinvest.group.domain.AppUser;
import cm.batikinvest.group.domain.enums.UserRole;
import cm.batikinvest.group.repository.AppUserRepository;
import cm.batikinvest.group.web.dto.AuthDtos;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService audit;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AuditService audit) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.audit = audit;
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> ApiException.unauthorized("Identifiants invalides."));
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            audit.record(user.getEmail(), "LOGIN", "AppUser", user.getId(), "Echec de connexion", "ECHEC");
            throw ApiException.unauthorized("Identifiants invalides.");
        }
        user.setLastLoginAt(Instant.now());
        users.save(user);
        audit.record(user.getEmail(), "LOGIN", "AppUser", user.getId(), "Connexion reussie");
        return new AuthDtos.AuthResponse(jwtService.issue(user), "Bearer", jwtService.ttlMinutes(),
                AuthDtos.UserDto.from(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserDto currentUser() {
        return users.findByEmailIgnoreCase(SecurityUtils.actor())
                .map(AuthDtos.UserDto::from)
                .orElseThrow(() -> ApiException.unauthorized("Session invalide."));
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.UserDto> listUsers() {
        return users.findAll().stream()
                .sorted(Comparator.comparing(AppUser::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(AuthDtos.UserDto::from)
                .toList();
    }

    @Transactional
    public AuthDtos.UserDto createUser(AuthDtos.CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_EXISTS", "Un compte utilise deja cet email.", List.of());
        }
        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        users.save(user);
        audit.record(SecurityUtils.actor(), "USER_CREATED", "AppUser", user.getId(),
                "Creation du compte " + email + " (" + request.role() + ")");
        return AuthDtos.UserDto.from(user);
    }

    @Transactional
    public AuthDtos.UserDto updateUser(Long id, AuthDtos.UpdateUserRequest request) {
        AppUser user = users.findById(id)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable."));
        String actor = SecurityUtils.actor();
        boolean isSelf = user.getEmail().equalsIgnoreCase(actor);
        if (isSelf && (request.active() != null && !request.active()
                || request.role() != null && request.role() != user.getRole())) {
            throw ApiException.badRequest("SELF_UPDATE_FORBIDDEN",
                    "Vous ne pouvez pas modifier votre propre role ni desactiver votre compte.");
        }
        if (request.role() != null && request.role() != user.getRole()) {
            if (user.getRole() == UserRole.ADMIN && request.role() != UserRole.ADMIN) {
                long admins = users.findAll().stream()
                        .filter(u -> u.isActive() && u.getRole() == UserRole.ADMIN)
                        .count();
                if (admins <= 1) {
                    throw ApiException.conflict("LAST_ADMIN", "Au moins un administrateur actif est requis.", List.of());
                }
            }
            user.setRole(request.role());
        }
        if (request.active() != null) {
            if (!request.active() && user.getRole() == UserRole.ADMIN) {
                long admins = users.findAll().stream()
                        .filter(u -> u.isActive() && u.getRole() == UserRole.ADMIN)
                        .count();
                if (admins <= 1) {
                    throw ApiException.conflict("LAST_ADMIN", "Au moins un administrateur actif est requis.", List.of());
                }
            }
            user.setActive(request.active());
        }
        users.save(user);
        audit.record(actor, "USER_UPDATED", "AppUser", user.getId(),
                "role=" + user.getRole() + ", actif=" + user.isActive());
        return AuthDtos.UserDto.from(user);
    }
}
