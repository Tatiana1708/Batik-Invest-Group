package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.SecurityUtils;
import cm.renova.gestion.config.JwtService;
import cm.renova.gestion.domain.AppUser;
import cm.renova.gestion.repository.AppUserRepository;
import cm.renova.gestion.web.dto.AuthDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository userRepository;
    private final JwtService jwtService;
    private final PermissionService permissionService;
    private final AuditService auditService;

    /** ADM-01 : un compte desactive ne peut plus se connecter. */
    @Transactional
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        AppUser user = userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> ApiException.unauthorized("Compte inconnu."));
        if (!user.isActive()) {
            throw ApiException.forbidden("Ce compte est desactive. Contactez l'administrateur.");
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        auditService.logAs(user.getUsername(), "CONNEXION", "AppUser", user.getId(),
                "Connexion reussie (" + user.getRole() + ")");
        String token = jwtService.generate(user.getUsername(), user.getRole().name(), user.getFullName());
        return new AuthDtos.LoginResponse(token, jwtService.ttlMinutes(), summary(user),
                permissionService.matrix(user.getRole()));
    }

    @Transactional(readOnly = true)
    public AuthDtos.MeResponse me() {
        AppUser user = SecurityUtils.currentUser();
        return new AuthDtos.MeResponse(summary(user), permissionService.matrix(user.getRole()));
    }

    public AuthDtos.UserSummary summary(AppUser user) {
        return new AuthDtos.UserSummary(user.getId(), user.getUsername(), user.getFullName(),
                user.getEmail(), user.getPhone(), user.getRole().name(), user.isActive(),
                user.isMfaEnabled(), user.getLastLoginAt(), user.getCreatedAt());
    }
}
