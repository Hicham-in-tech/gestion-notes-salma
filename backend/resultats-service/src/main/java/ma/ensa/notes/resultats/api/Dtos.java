package ma.ensa.notes.resultats.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import ma.ensa.notes.resultats.domain.Decision;
import ma.ensa.notes.resultats.domain.Resultat;
import ma.ensa.notes.resultats.domain.ResultatLigne;
import ma.ensa.notes.resultats.domain.Statut;

public final class Dtos {

    private Dtos() {
    }

    /** Identifie une session de deliberation : filiere + semestre + annee. */
    public record SessionRequest(
            @NotNull Long filiereId,
            @NotBlank @Pattern(regexp = "S[1-6]", message = "Semestre attendu : S1 a S6") String semestre,
            @NotBlank @Pattern(regexp = "\\d{4}/\\d{4}", message = "Format attendu : 2025/2026") String anneeUniversitaire,
            Boolean force) {
    }

    public record LigneResponse(Long matiereId, String matiereCode, String intitule, double coefficient,
                                Double noteFinale, String statut) {
        static LigneResponse of(ResultatLigne l) {
            return new LigneResponse(l.getMatiereId(), l.getMatiereCode(), l.getIntitule(), l.getCoefficient(),
                    l.getNoteFinale(), l.getStatut());
        }
    }

    public record ResultatResponse(Long id, Long etudiantId, String cne, String etudiantNom, Long filiereId,
                                   String filiereCode, String filiereNom, String semestre, String anneeUniversitaire,
                                   Double moyenne, String mention, Decision decision, Integer rang, boolean complet,
                                   Statut statut, Instant dateCalcul, Instant datePublication,
                                   List<LigneResponse> lignes) {
        public static ResultatResponse of(Resultat r) {
            return new ResultatResponse(r.getId(), r.getEtudiantId(), r.getCne(), r.getEtudiantNom(), r.getFiliereId(),
                    r.getFiliereCode(), r.getFiliereNom(), r.getSemestre(), r.getAnneeUniversitaire(), r.getMoyenne(),
                    r.getMention(), r.getDecision(), r.getRang(), r.isComplet(), r.getStatut(), r.getDateCalcul(),
                    r.getDatePublication(), r.getLignes().stream().map(LigneResponse::of).toList());
        }
    }

    public record OperationResponse(String operation, int resultats, int incomplets, String message) {
    }

    public record Statistiques(long effectif, long admis, long rattrapage, long ajournes, long incomplets,
                               Double moyenneGenerale, Double meilleure, Double plusFaible, Double tauxReussite,
                               Map<String, Long> mentions, Statut statut) {
    }
}
