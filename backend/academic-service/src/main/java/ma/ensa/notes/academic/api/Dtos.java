package ma.ensa.notes.academic.api;

import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ma.ensa.notes.academic.domain.Etudiant;
import ma.ensa.notes.academic.domain.Filiere;
import ma.ensa.notes.academic.domain.Matiere;

public final class Dtos {

    private Dtos() {
    }

    public record FiliereRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 150) String nom,
                                 @Size(max = 120) String departement) {
    }

    public record FiliereResponse(Long id, String code, String nom, String departement) {
        public static FiliereResponse of(Filiere f) {
            return new FiliereResponse(f.getId(), f.getCode(), f.getNom(), f.getDepartement());
        }
    }

    public record MatiereRequest(
            @NotBlank @Size(max = 20) String code,
            @NotBlank @Size(max = 150) String intitule,
            @NotNull @DecimalMin(value = "0.5") @DecimalMax(value = "10") Double coefficient,
            @NotBlank @Pattern(regexp = "S[1-6]", message = "Semestre attendu : S1 a S6") String semestre,
            @NotNull Long filiereId,
            Long enseignantId,
            @Size(max = 120) String enseignantNom) {
    }

    public record MatiereResponse(Long id, String code, String intitule, double coefficient, String semestre,
                                  Long filiereId, String filiereCode, String filiereNom,
                                  Long enseignantId, String enseignantNom) {
        public static MatiereResponse of(Matiere m) {
            return new MatiereResponse(m.getId(), m.getCode(), m.getIntitule(), m.getCoefficient(), m.getSemestre(),
                    m.getFiliere().getId(), m.getFiliere().getCode(), m.getFiliere().getNom(),
                    m.getEnseignantId(), m.getEnseignantNom());
        }
    }

    public record EtudiantRequest(
            @NotBlank @Size(max = 20) String cne,
            @NotBlank @Size(max = 80) String nom,
            @NotBlank @Size(max = 80) String prenom,
            @Email @Size(max = 120) String email,
            LocalDate dateNaissance,
            @NotNull Long filiereId,
            @Pattern(regexp = "\\d{4}/\\d{4}", message = "Format attendu : 2025/2026") String promotion,
            /** Si vrai, un compte ETUDIANT est cree dans auth-service (mot de passe initial = CNE). */
            Boolean creerCompte) {
    }

    public record EtudiantResponse(Long id, String cne, String nom, String prenom, String email,
                                   LocalDate dateNaissance, Long filiereId, String filiereCode, String filiereNom,
                                   String promotion, Long userId) {
        public static EtudiantResponse of(Etudiant e) {
            return new EtudiantResponse(e.getId(), e.getCne(), e.getNom(), e.getPrenom(), e.getEmail(),
                    e.getDateNaissance(), e.getFiliere().getId(), e.getFiliere().getCode(), e.getFiliere().getNom(),
                    e.getPromotion(), e.getUserId());
        }
    }
}
