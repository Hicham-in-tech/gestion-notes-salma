package ma.ensa.notes.auth.user;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tools.jackson.databind.json.JsonMapper;

/** Emission des jetons JWT signes HS256 (verifies ensuite par l'API Gateway). */
@Service
public class JwtService {

    private final byte[] secret;
    private final long ttlSeconds;
    private final JsonMapper json = JsonMapper.builder().build();

    public JwtService(@Value("${security.jwt.secret}") String secret,
                      @Value("${security.jwt.ttl-seconds:28800}") long ttlSeconds) {
        if (secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins 32 caracteres");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlSeconds;
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }

    public String issue(AppUser user) {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", user.getUsername());
        claims.put("uid", user.getId());
        claims.put("role", user.getRole().name());
        claims.put("nom", user.getNomComplet());
        if (user.getEtudiantId() != null) {
            claims.put("etudiantId", user.getEtudiantId());
        }
        claims.put("iat", now);
        claims.put("exp", now + ttlSeconds);
        try {
            Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
            String header = b64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
            String payload = b64.encodeToString(json.writeValueAsBytes(claims));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            String signature = b64.encodeToString(mac.doFinal((header + "." + payload).getBytes(StandardCharsets.UTF_8)));
            return header + "." + payload + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de signer le jeton", e);
        }
    }
}
