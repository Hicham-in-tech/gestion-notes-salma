package ma.ensa.notes.resultats.client;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Clients REST vers academic-service et notes-service (resolus via Eureka). */
@Component
public class RemoteClients {

    private final RestClient academic;
    private final RestClient notes;

    public RemoteClients(@LoadBalanced RestClient.Builder builder) {
        this.academic = builder.clone().baseUrl("http://academic-service").build();
        this.notes = builder.clone().baseUrl("http://notes-service").build();
    }

    public record FiliereDto(Long id, String code, String nom) {
    }

    public record MatiereDto(Long id, String code, String intitule, double coefficient, String semestre) {
    }

    public record EtudiantDto(Long id, String cne, String nom, String prenom) {
    }

    public record NoteDto(Long etudiantId, Long matiereId, Double noteFinale) {
    }

    public FiliereDto filiere(Long id) {
        return academic.get().uri("/api/filieres/{id}", id).retrieve().body(FiliereDto.class);
    }

    public List<MatiereDto> matieres(Long filiereId, String semestre) {
        return academic.get().uri(u -> u.path("/api/matieres").queryParam("filiereId", filiereId)
                .queryParam("semestre", semestre).build())
                .retrieve().body(new ParameterizedTypeReference<List<MatiereDto>>() {
                });
    }

    public List<EtudiantDto> etudiants(Long filiereId) {
        return academic.get().uri(u -> u.path("/api/etudiants").queryParam("filiereId", filiereId).build())
                .retrieve().body(new ParameterizedTypeReference<List<EtudiantDto>>() {
                });
    }

    public List<NoteDto> notes(Long filiereId, String semestre, String annee) {
        return notes.get().uri(u -> u.path("/api/notes").queryParam("filiereId", filiereId)
                .queryParam("semestre", semestre).queryParam("annee", annee).build())
                .retrieve().body(new ParameterizedTypeReference<List<NoteDto>>() {
                });
    }

    public void verrouiller(Long filiereId, String semestre, String annee, boolean verrouille) {
        notes.post().uri("/api/notes/verrouillage")
                .body(Map.of("filiereId", filiereId, "semestre", semestre, "anneeUniversitaire", annee,
                        "verrouille", verrouille))
                .retrieve().toBodilessEntity();
    }
}
