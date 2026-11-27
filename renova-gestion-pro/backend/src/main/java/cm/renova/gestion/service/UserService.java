package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.SecurityUtils;
import cm.renova.gestion.domain.AppUser;
import cm.renova.gestion.repository.AppUserRepository;
import cm.renova.gestion.web.dto.AuthDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** ADM-01/02 : comptes nominatifs, roles et desactivation sans perte d'historique. */
@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<AuthDtos.UserSummary> list() {
        return repository.findAllByOrderByFullNameAsc().stream().map(authService::summary).toList();
    }

    @Transactional
    public AuthDtos.UserSummary create(AuthDtos.CreateUserRequest request) {
        String username = request.username().trim();
        if (repository.existsByUsernameIgnoreCase(username)) {
            throw ApiException.conflict("L'identifiant " + username + " est deja utilise.");
        }
        if (request.email() != null && !request.email().isBlank()
                && repository.existsByEmailIgnoreCase(request.email())) {
            throw ApiException.conflict("L'email " + request.email() + " est deja utilise.");
        }
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        user.setMfaEnabled(Boolean.TRUE.equals(request.mfaEnabled()));
        repository.save(user);
        auditService.log("COMPTE_CREE", "AppUser", user.getId(), username + " / " + user.getRole());
        return authService.summary(user);
    }

    @Transactional
    public AuthDtos.UserSummary update(Long id, AuthDtos.UpdateUserRequest request) {
        AppUser user = require(id);
        if (!request.active() && user.getUsername().equalsIgnoreCase(SecurityUtils.currentUsername())) {
            throw ApiException.badRequest("Vous ne pouvez pas desactiver votre propre compte.");
        }
        if (request.email() != null && !request.email().isBlank()
                && !request.email().equalsIgnoreCase(user.getEmail())
                && repository.existsByEmailIgnoreCase(request.email())) {
            throw ApiException.conflict("L'email " + request.email() + " est deja utilise.");
        }
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        user.setRole(request.role());
        user.setActive(request.active());
        if (request.mfaEnabled() != null) {
            user.setMfaEnabled(request.mfaEnabled());
        }
        repository.save(user);
        auditService.log("COMPTE_MODIFIE", "AppUser", user.getId(),
                user.getUsername() + " / actif=" + user.isActive() + " / role=" + user.getRole());
        return authService.summary(user);
    }

    @Transactional
    public void resetPassword(Long id, AuthDtos.ResetPasswordRequest request) {
        AppUser user = require(id);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        repository.save(user);
        auditService.log("MOT_DE_PASSE_REINITIALISE", "AppUser", user.getId(), user.getUsername());
    }

    private AppUser require(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Compte introuvable : " + id));
    }
}
