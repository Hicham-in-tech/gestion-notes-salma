package ma.ensa.notes.gateway;

import java.util.List;
import java.util.Map;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Filtre global : toute requete /api/** (sauf login) doit porter un JWT valide.
 * Le gateway supprime les en-tetes X-User-* envoyes par le client puis injecte
 * l'identite verifiee, que les microservices utilisent pour leurs autorisations.
 */
@Component
public class AuthenticationFilter implements GlobalFilter, Ordered {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_NAME = "X-User-Name";
    public static final String USER_ROLE = "X-User-Role";
    public static final String ETUDIANT_ID = "X-Etudiant-Id";

    private static final List<String> PUBLIC_PATHS = List.of("/api/auth/login", "/actuator/health");

    private final JwtVerifier jwtVerifier;

    public AuthenticationFilter(JwtVerifier jwtVerifier) {
        this.jwtVerifier = jwtVerifier;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        ServerHttpRequest.Builder cleaned = request.mutate().headers(h -> {
            h.remove(USER_ID);
            h.remove(USER_NAME);
            h.remove(USER_ROLE);
            h.remove(ETUDIANT_ID);
        });

        if (HttpMethod.OPTIONS.equals(request.getMethod()) || PUBLIC_PATHS.contains(path) || !path.startsWith("/api/")) {
            return chain.filter(exchange.mutate().request(cleaned.build()).build());
        }

        String auth = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return reject(exchange, "Authentification requise");
        }
        Map<String, Object> claims = jwtVerifier.verify(auth.substring(7));
        if (claims == null) {
            return reject(exchange, "Jeton invalide ou expire");
        }

        cleaned.headers(h -> {
            h.set(USER_ID, String.valueOf(claims.get("uid")));
            h.set(USER_NAME, String.valueOf(claims.get("sub")));
            h.set(USER_ROLE, String.valueOf(claims.get("role")));
            Object etudiantId = claims.get("etudiantId");
            if (etudiantId != null) {
                h.set(ETUDIANT_ID, String.valueOf(etudiantId));
            }
        });
        return chain.filter(exchange.mutate().request(cleaned.build()).build());
    }

    private Mono<Void> reject(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"" + message + "\"}").getBytes();
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
