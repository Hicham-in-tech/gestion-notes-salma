package ma.ensa.notes.gateway;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/**
 * Verifie les jetons JWT (HS256) emis par auth-service.
 * Le secret est partage via la variable d'environnement JWT_SECRET.
 */
@Component
public class JwtVerifier {

    private final byte[] secret;
    private final JsonMapper json = JsonMapper.builder().build();

    public JwtVerifier(@Value("${security.jwt.secret}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    /** Retourne les claims si le jeton est valide, sinon null. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] expected = mac.doFinal((parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8));
            byte[] given = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expected, given)) {
                return null;
            }
            Map<String, Object> header = json.readValue(Base64.getUrlDecoder().decode(parts[0]), Map.class);
            if (!"HS256".equals(header.get("alg"))) {
                return null;
            }
            Map<String, Object> claims = json.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            Object exp = claims.get("exp");
            if (!(exp instanceof Number n) || Instant.now().getEpochSecond() >= n.longValue()) {
                return null;
            }
            return claims;
        } catch (Exception e) {
            return null;
        }
    }
}
