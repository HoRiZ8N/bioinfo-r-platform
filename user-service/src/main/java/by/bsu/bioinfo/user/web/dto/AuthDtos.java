package by.bsu.bioinfo.user.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 100, message = "Пароль должен содержать от 8 до 100 символов") String password,
            @NotBlank @Size(max = 255) String fullName,
            @Size(max = 255) String organization
    ) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 255) String fullName,
            @Size(max = 255) String organization
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 100, message = "Пароль должен содержать от 8 до 100 символов") String newPassword
    ) {
    }

    public record UserResponse(UUID id, String email, String fullName, String organization, Instant createdAt) {
    }

    public record TokenResponse(String accessToken, long expiresIn, UserResponse user) {
    }
}
