package ma.ensa.notes.auth.user;

import java.time.Instant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UserDtos {

    private UserDtos() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String token, long expiresIn, UserResponse user) {
    }

    public record UserRequest(
            @NotBlank @Size(max = 80) String username,
            @Email String email,
            @NotBlank @Size(max = 120) String nomComplet,
            @Size(min = 6, message = "6 caracteres minimum") String password,
            @NotNull Role role,
            Long etudiantId,
            Boolean actif) {
    }

    public record UserResponse(Long id, String username, String email, String nomComplet, Role role,
                               Long etudiantId, boolean actif, Instant createdAt) {
        public static UserResponse of(AppUser u) {
            return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getNomComplet(), u.getRole(),
                    u.getEtudiantId(), u.isActif(), u.getCreatedAt());
        }
    }
}
