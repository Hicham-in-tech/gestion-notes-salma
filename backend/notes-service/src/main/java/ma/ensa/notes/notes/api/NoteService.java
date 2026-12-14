package ma.ensa.notes.notes.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ma.ensa.notes.notes.api.Dtos.LigneSaisie;
import ma.ensa.notes.notes.api.Dtos.NoteRequest;
import ma.ensa.notes.notes.api.Dtos.NoteResponse;
import ma.ensa.notes.notes.api.Dtos.NoteUpdateRequest;
import ma.ensa.notes.notes.api.Dtos.SaisieGroupeeRequest;
import ma.ensa.notes.notes.api.Dtos.SaisieGroupeeResponse;
import ma.ensa.notes.notes.api.Dtos.StatistiquesMatiere;
import ma.ensa.notes.notes.client.AcademicClient;
import ma.ensa.notes.notes.client.AcademicClient.EtudiantDto;
import ma.ensa.notes.notes.client.AcademicClient.MatiereDto;
import ma.ensa.notes.notes.domain.Note;
import ma.ensa.notes.notes.domain.NoteCalculator;
import ma.ensa.notes.notes.domain.NoteHistorique;
import ma.ensa.notes.notes.domain.NoteHistoriqueRepository;
import ma.ensa.notes.notes.domain.NoteRepository;
import ma.ensa.notes.notes.web.ApiException;
import ma.ensa.notes.notes.web.CurrentUser;

@Service
public class NoteService {

    private final NoteRepository notes;
    private final NoteHistoriqueRepository historique;
    private final NoteCalculator calculator;
    private final AcademicClient academic;

    public NoteService(NoteRepository notes, NoteHistoriqueRepository historique, NoteCalculator calculator,
                       AcademicClient academic) {
        this.notes = notes;
        this.historique = historique;
        this.calculator = calculator;
        this.academic = academic;
    }

    /** Recupere la matiere et verifie que l'utilisateur peut y saisir des notes. */
    public MatiereDto matiereAutorisee(Long matiereId, CurrentUser user) {
        MatiereDto matiere = academic.matiere(matiereId);
        if (user.is(CurrentUser.ENSEIGNANT) && !Objects.equals(matiere.enseignantId(), user.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Vous n'etes pas responsable de la matiere " + matiere.code());
        }
        return matiere;
    }

    @Transactional
    public NoteResponse creer(NoteRequest r, CurrentUser user) {
        MatiereDto matiere = matiereAutorisee(r.matiereId(), user);
        verifierInscrits(matiere, Set.of(r.etudiantId()));
        if (notes.findByEtudiantIdAndMatiereIdAndAnneeUniversitaire(r.etudiantId(), r.matiereId(),
                r.anneeUniversitaire()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Une note existe deja : utilisez la modification");
        }
        Note n = nouvelle(r.etudiantId(), matiere, r.anneeUniversitaire(), user);
        appliquer(n, r.noteControle(), r.noteExamen(), r.noteRattrapage());
        return NoteResponse.of(notes.save(n));
    }

    @Transactional
    public SaisieGroupeeResponse saisieGroupee(SaisieGroupeeRequest r, CurrentUser user) {
        MatiereDto matiere = matiereAutorisee(r.matiereId(), user);
        verifierInscrits(matiere, r.notes().stream().map(LigneSaisie::etudiantId).collect(Collectors.toSet()));

        Map<Long, Note> existantes = notes.findByMatiereIdAndAnneeUniversitaire(r.matiereId(), r.anneeUniversitaire())
                .stream().collect(Collectors.toMap(Note::getEtudiantId, n -> n));
        int crees = 0;
        int modifies = 0;
        int ignores = 0;
        List<NoteResponse> result = new ArrayList<>();
        for (LigneSaisie ligne : r.notes()) {
            Note n = existantes.get(ligne.etudiantId());
            if (n == null) {
                if (ligne.noteControle() == null && ligne.noteExamen() == null && ligne.noteRattrapage() == null) {
                    ignores++;
                    continue;
                }
                n = nouvelle(ligne.etudiantId(), matiere, r.anneeUniversitaire(), user);
                appliquer(n, ligne.noteControle(), ligne.noteExamen(), ligne.noteRattrapage());
                crees++;
            } else {
                String avant = resume(n);
                if (avant.equals(resume(ligne.noteControle(), ligne.noteExamen(), ligne.noteRattrapage()))) {
                    ignores++;
                    result.add(NoteResponse.of(n));
                    continue;
                }
                verifierModifiable(n);
                appliquer(n, ligne.noteControle(), ligne.noteExamen(), ligne.noteRattrapage());
                historique.save(new NoteHistorique(n.getId(), avant, resume(n),
                        r.motif() == null || r.motif().isBlank() ? "Saisie groupee" : r.motif(), user.username()));
                modifies++;
            }
            result.add(NoteResponse.of(notes.save(n)));
        }
        return new SaisieGroupeeResponse(crees, modifies, ignores, result);
    }

    @Transactional
    public NoteResponse modifier(Long id, NoteUpdateRequest r, CurrentUser user) {
        Note n = trouver(id);
        matiereAutorisee(n.getMatiereId(), user);
        verifierModifiable(n);
        String avant = resume(n);
        appliquer(n, r.noteControle(), r.noteExamen(), r.noteRattrapage());
        historique.save(new NoteHistorique(n.getId(), avant, resume(n), r.motif(), user.username()));
        return NoteResponse.of(notes.save(n));
    }

    @Transactional
    public void supprimer(Long id) {
        Note n = trouver(id);
        verifierModifiable(n);
        historique.deleteByNoteId(id);
        notes.delete(n);
    }

    @Transactional
    public int verrouiller(Long filiereId, String semestre, String annee, boolean verrouille) {
        return notes.setVerrouillage(filiereId, semestre, annee, verrouille);
    }

    public StatistiquesMatiere statistiques(Long matiereId, String annee) {
        List<Double> finales = notes.findByMatiereIdAndAnneeUniversitaire(matiereId, annee).stream()
                .map(Note::getNoteFinale).filter(Objects::nonNull).toList();
        if (finales.isEmpty()) {
            return new StatistiquesMatiere(matiereId, annee, 0, null, null, null, null, 0, null);
        }
        double moyenne = finales.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = finales.stream().mapToDouble(v -> (v - moyenne) * (v - moyenne)).average().orElse(0);
        long valides = finales.stream().filter(v -> v >= 10).count();
        return new StatistiquesMatiere(matiereId, annee, finales.size(), round(moyenne),
                finales.stream().mapToDouble(Double::doubleValue).min().orElse(0),
                finales.stream().mapToDouble(Double::doubleValue).max().orElse(0),
                round(Math.sqrt(variance)), valides, round(100.0 * valides / finales.size()));
    }

    public Note trouver(Long id) {
        return notes.findById(id).orElseThrow(() -> ApiException.notFound("Note", id));
    }

    private void verifierInscrits(MatiereDto matiere, Set<Long> etudiantIds) {
        Set<Long> inscrits = academic.etudiantsDeFiliere(matiere.filiereId()).stream()
                .map(EtudiantDto::id).collect(Collectors.toSet());
        List<Long> inconnus = etudiantIds.stream().filter(id -> !inscrits.contains(id)).toList();
        if (!inconnus.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Etudiant(s) non inscrit(s) dans la filiere " + matiere.filiereCode() + " : " + inconnus);
        }
    }

    private void verifierModifiable(Note n) {
        if (n.isVerrouille()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Resultats publies : la note est verrouillee (depublier les resultats pour la modifier)");
        }
    }

    private Note nouvelle(Long etudiantId, MatiereDto matiere, String annee, CurrentUser user) {
        Note n = new Note();
        n.setEtudiantId(etudiantId);
        n.setMatiereId(matiere.id());
        n.setFiliereId(matiere.filiereId());
        n.setSemestre(matiere.semestre());
        n.setAnneeUniversitaire(annee);
        n.setSaisiePar(user.username());
        return n;
    }

    private void appliquer(Note n, Double cc, Double examen, Double rattrapage) {
        n.setNoteControle(cc);
        n.setNoteExamen(examen);
        n.setNoteRattrapage(rattrapage);
        n.setNoteFinale(calculator.calculer(cc, examen, rattrapage));
    }

    private static String resume(Note n) {
        return resume(n.getNoteControle(), n.getNoteExamen(), n.getNoteRattrapage());
    }

    private static String resume(Double cc, Double examen, Double rattrapage) {
        return "CC=" + fmt(cc) + " ; Examen=" + fmt(examen) + " ; Rattrapage=" + fmt(rattrapage);
    }

    private static String fmt(Double v) {
        return v == null ? "-" : String.valueOf(v);
    }

    private static Double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
