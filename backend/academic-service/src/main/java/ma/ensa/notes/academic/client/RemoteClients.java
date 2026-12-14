package ma.ensa.notes.academic.client;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Appels REST vers les autres microservices (resolus via Eureka). */
@Component
public class RemoteClients {

    private final RestClient auth;
    private final RestClient notes;

    public RemoteClients(@LoadBalanced RestClient.Builder builder) {
        this.auth = builder.clone().baseUrl("http://auth-service").build();
        this.notes = builder.clone().baseUrl("http://notes-service").build();
    }

    public record UserCreated(Long id, String username) {
    }

    /** Cree le compte de connexion d'un etudiant dans auth-service. */
    public UserCreated createStudentAccount(String username, String email, String nomComplet, String password,
                                            Long etudiantId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("email", email);
        body.put("nomComplet", nomComplet);
        body.put("password", password);
        body.put("role", "ETUDIANT");
        body.put("etudiantId", etudiantId);
        return auth.post().uri("/api/users").body(body).retrieve().body(UserCreated.class);
    }

    public void deleteAccount(Long userId) {
        auth.delete().uri("/api/users/{id}", userId).retrieve().toBodilessEntity();
    }

    /** Nombre de notes rattachees a une matiere ou a un etudiant (integrite inter-services). */
    public long countNotes(String param, Long id) {
        Long count = notes.get().uri(u -> u.path("/api/notes/count").queryParam(param, id).build())
                .retrieve().body(Long.class);
        return count == null ? 0 : count;
    }
}
