package cm.renova.gestion.web.controller;

import cm.renova.gestion.service.AuthService;
import cm.renova.gestion.web.dto.AuthDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthDtos.LoginResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public AuthDtos.MeResponse me() {
        return authService.me();
    }

    @GetMapping("/roles")
    public Map<String, String> roles() {
        return java.util.Arrays.stream(cm.renova.gestion.domain.enums.UserRole.values())
                .collect(java.util.stream.Collectors.toMap(Enum::name,
                        role -> switch (role) {
                            case ADMIN -> "Administrateur";
                            case DIRECTION -> "Direction";
                            case COMMERCIAL -> "Commercial";
                            case COMPTABLE -> "Comptable";
                            case CHEF_CHANTIER -> "Chef de chantier";
                            case ATELIER -> "Atelier";
                            case RH -> "Ressources humaines";
                            case EMPLOYE -> "Employe";
                        },
                        (left, right) -> left, java.util.LinkedHashMap::new));
    }
}
