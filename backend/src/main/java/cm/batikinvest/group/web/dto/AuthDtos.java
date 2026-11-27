package cm.batikinvest.group.web.dto;

import cm.batikinvest.group.domain.AppUser;
import cm.batikinvest.group.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "L'email est obligatoire")
            @Email(message = "Format d'email invalide")
            String email,
            @NotBlank(message = "Le mot de passe est obligatoire")
            String password) {
    }

    public record UserDto(Long id, String fullName, String email, UserRole role, boolean active,
                          Instant lastLoginAt) {

        public static UserDto from(AppUser user) {
            return new UserDto(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                    user.isActive(), user.getLastLoginAt());
        }
    }

    public record AuthResponse(String token, String tokenType, long expiresInMinutes, UserDto user) {
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 8, max = 100, message = "8 caracteres minimum") String password,
            @NotNull UserRole role) {
    }

    public record UpdateUserRequest(UserRole role, Boolean active) {
    }
}
