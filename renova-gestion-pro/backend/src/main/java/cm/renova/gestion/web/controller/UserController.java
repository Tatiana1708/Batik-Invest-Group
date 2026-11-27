package cm.renova.gestion.web.controller;

import cm.renova.gestion.service.UserService;
import cm.renova.gestion.web.dto.AuthDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<AuthDtos.UserSummary> list() {
        return userService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.UserSummary create(@Valid @RequestBody AuthDtos.CreateUserRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    public AuthDtos.UserSummary update(@PathVariable Long id,
                                       @Valid @RequestBody AuthDtos.UpdateUserRequest request) {
        return userService.update(id, request);
    }

    @PostMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id,
                              @Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        userService.resetPassword(id, request);
    }
}
