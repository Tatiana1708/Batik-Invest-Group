package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record UserSummary(Long id, String username, String fullName, String email, String phone,
                              String role, boolean active, boolean mfaEnabled, Instant lastLoginAt,
                              Instant createdAt) {
    }

    public record LoginResponse(String token, long expiresInMinutes, UserSummary user,
                                Map<String, Map<String, Boolean>> permissions) {
    }

    public record MeResponse(UserSummary user, Map<String, Map<String, Boolean>> permissions) {
    }

    public record CreateUserRequest(@NotBlank @Size(max = 60) String username,
                                    @NotBlank @Size(max = 120) String fullName,
                                    @Email @Size(max = 140) String email,
                                    @Size(max = 30) String phone,
                                    @NotBlank @Size(min = 8, max = 72) String password,
                                    @NotNull UserRole role,
                                    Boolean mfaEnabled) {
    }

    public record UpdateUserRequest(@NotBlank @Size(max = 120) String fullName,
                                    @Email @Size(max = 140) String email,
                                    @Size(max = 30) String phone,
                                    @NotNull UserRole role,
                                    boolean active,
                                    Boolean mfaEnabled) {
    }

    public record ResetPasswordRequest(@NotBlank @Size(min = 8, max = 72) String password) {
    }
}
