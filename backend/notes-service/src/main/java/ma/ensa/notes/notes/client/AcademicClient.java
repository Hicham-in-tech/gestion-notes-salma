package ma.ensa.notes.notes.client;

import java.util.List;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Client REST vers academic-service (resolution via Eureka). */
@Component
public class AcademicClient {

    private final RestClient client;

    public AcademicClient(@LoadBalanced RestClient.Builder builder) {
        this.client = builder.clone().baseUrl("http://academic-service").build();
    }

    public record MatiereDto(Long id, String code, String intitule, double coefficient, String semestre,
                             Long filiereId, String filiereCode, Long enseignantId) {
    }

    public record EtudiantDto(Long id, String cne, String nom, String prenom, Long filiereId) {
    }

    public MatiereDto matiere(Long id) {
        return client.get().uri("/api/matieres/{id}", id).retrieve().body(MatiereDto.class);
    }

    public List<EtudiantDto> etudiantsDeFiliere(Long filiereId) {
        return client.get().uri(u -> u.path("/api/etudiants").queryParam("filiereId", filiereId).build())
                .retrieve().body(new ParameterizedTypeReference<List<EtudiantDto>>() {
                });
    }
}
