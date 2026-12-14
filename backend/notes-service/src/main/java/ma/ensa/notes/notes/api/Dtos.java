package ma.ensa.notes.notes.api;

import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ma.ensa.notes.notes.domain.Note;

public final class Dtos {

    private Dtos() {
    }

    public static final String ANNEE_REGEX = "\\d{4}/\\d{4}";

    public record NoteRequest(
            @NotNull Long etudiantId,
            @NotNull Long matiereId,
            @NotBlank @Pattern(regexp = ANNEE_REGEX, message = "Format attendu : 2025/2026") String anneeUniversitaire,
            @DecimalMin("0") @DecimalMax("20") Double noteControle,
            @DecimalMin("0") @DecimalMax("20") Double noteExamen,
            @DecimalMin("0") @DecimalMax("20") Double noteRattrapage) {
    }

    public record NoteUpdateRequest(
            @DecimalMin("0") @DecimalMax("20") Double noteControle,
            @DecimalMin("0") @DecimalMax("20") Double noteExamen,
            @DecimalMin("0") @DecimalMax("20") Double noteRattrapage,
            @NotBlank(message = "Le motif de modification est obligatoire") @Size(max = 255) String motif) {
    }

    public record LigneSaisie(
            @NotNull Long etudiantId,
            @DecimalMin("0") @DecimalMax("20") Double noteControle,
            @DecimalMin("0") @DecimalMax("20") Double noteExamen,
            @DecimalMin("0") @DecimalMax("20") Double noteRattrapage) {
    }

    public record SaisieGroupeeRequest(
            @NotNull Long matiereId,
            @NotBlank @Pattern(regexp = ANNEE_REGEX, message = "Format attendu : 2025/2026") String anneeUniversitaire,
            @Size(max = 255) String motif,
            @NotEmpty List<@Valid LigneSaisie> notes) {
    }

    public record VerrouillageRequest(@NotNull Long filiereId, @NotBlank String semestre,
                                      @NotBlank String anneeUniversitaire, boolean verrouille) {
    }

    public record NoteResponse(Long id, Long etudiantId, Long matiereId, Long filiereId, String semestre,
                               String anneeUniversitaire, Double noteControle, Double noteExamen,
                               Double noteRattrapage, Double noteFinale, boolean verrouille, String saisiePar,
                               Instant createdAt, Instant updatedAt) {
        public static NoteResponse of(Note n) {
            return new NoteResponse(n.getId(), n.getEtudiantId(), n.getMatiereId(), n.getFiliereId(), n.getSemestre(),
                    n.getAnneeUniversitaire(), n.getNoteControle(), n.getNoteExamen(), n.getNoteRattrapage(),
                    n.getNoteFinale(), n.isVerrouille(), n.getSaisiePar(), n.getCreatedAt(), n.getUpdatedAt());
        }
    }

    public record SaisieGroupeeResponse(int crees, int modifies, int ignores, List<NoteResponse> notes) {
    }

    public record StatistiquesMatiere(Long matiereId, String anneeUniversitaire, long effectifNotes,
                                      Double moyenne, Double min, Double max, Double ecartType,
                                      long nbValides, Double tauxReussite) {
    }
}
