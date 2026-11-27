package cm.batikinvest.group.web.admin;

import cm.batikinvest.group.service.AuthService;
import cm.batikinvest.group.web.dto.AuthDtos;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AuthService authService;

    public AdminUserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public List<AuthDtos.UserDto> list() {
        return authService.listUsers();
    }

    @PostMapping
    public AuthDtos.UserDto create(@Valid @RequestBody AuthDtos.CreateUserRequest body) {
        return authService.createUser(body);
    }

    @PatchMapping("/{id}")
    public AuthDtos.UserDto update(@PathVariable Long id,
                                   @RequestBody AuthDtos.UpdateUserRequest body) {
        return authService.updateUser(id, body);
    }
}
