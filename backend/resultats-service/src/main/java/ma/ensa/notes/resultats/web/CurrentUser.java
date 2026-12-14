package ma.ensa.notes.resultats.web;

import java.util.Arrays;

import org.springframework.http.HttpStatus;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Identite de l'appelant, injectee par l'API Gateway apres verification du JWT
 * (en-tetes X-User-Id, X-User-Name, X-User-Role, X-Etudiant-Id).
 */
public record CurrentUser(Long id, String username, String role, Long etudiantId) {

    public static final String ADMIN = "ADMIN";
    public static final String ENSEIGNANT = "ENSEIGNANT";
    public static final String ETUDIANT = "ETUDIANT";

    public static CurrentUser from(HttpServletRequest request) {
        String role = request.getHeader("X-User-Role");
        if (role == null || role.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentification requise");
        }
        return new CurrentUser(parse(request.getHeader("X-User-Id")), request.getHeader("X-User-Name"),
                role, parse(request.getHeader("X-Etudiant-Id")));
    }

    private static Long parse(String value) {
        try {
            return value == null || value.isBlank() || "null".equals(value) ? null : Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public boolean is(String... roles) {
        return Arrays.asList(roles).contains(role);
    }

    public CurrentUser require(String... roles) {
        if (!is(roles)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Acces refuse pour le role " + role);
        }
        return this;
    }
}
