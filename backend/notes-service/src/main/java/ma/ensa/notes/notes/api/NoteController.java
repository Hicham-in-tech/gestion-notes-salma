package ma.ensa.notes.notes.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ma.ensa.notes.notes.api.Dtos.NoteRequest;
import ma.ensa.notes.notes.api.Dtos.NoteResponse;
import ma.ensa.notes.notes.api.Dtos.NoteUpdateRequest;
import ma.ensa.notes.notes.api.Dtos.SaisieGroupeeRequest;
import ma.ensa.notes.notes.api.Dtos.SaisieGroupeeResponse;
import ma.ensa.notes.notes.api.Dtos.StatistiquesMatiere;
import ma.ensa.notes.notes.api.Dtos.VerrouillageRequest;
import ma.ensa.notes.notes.domain.NoteCalculator;
import ma.ensa.notes.notes.domain.NoteHistorique;
import ma.ensa.notes.notes.domain.NoteHistoriqueRepository;
import ma.ensa.notes.notes.domain.NoteRepository;
import ma.ensa.notes.notes.web.ApiException;
import ma.ensa.notes.notes.web.CurrentUser;

/** Saisie, modification, consultation et statistiques des notes. */
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService service;
    private final NoteRepository notes;
    private final NoteHistoriqueRepository historique;
    private final NoteCalculator calculator;

    public NoteController(NoteService service, NoteRepository notes, NoteHistoriqueRepository historique,
                          NoteCalculator calculator) {
        this.service = service;
        this.notes = notes;
        this.historique = historique;
        this.calculator = calculator;
    }

    @GetMapping
    public List<NoteResponse> list(@RequestParam(required = false) Long matiereId,
                                   @RequestParam(required = false) Long etudiantId,
                                   @RequestParam(required = false) Long filiereId,
                                   @RequestParam(required = false) String semestre,
                                   @RequestParam(required = false) String annee,
                                   HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT);
        if (user.is(CurrentUser.ENSEIGNANT)) {
            if (matiereId == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Parametre matiereId requis pour un enseignant");
            }
            service.matiereAutorisee(matiereId, user);
        }
        return notes.search(matiereId, etudiantId, filiereId, blank(semestre), blank(annee)).stream()
                .map(NoteResponse::of).toList();
    }

    @GetMapping("/{id}")
    public NoteResponse get(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT);
        var note = service.trouver(id);
        service.matiereAutorisee(note.getMatiereId(), user);
        return NoteResponse.of(note);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse create(@Valid @RequestBody NoteRequest request, HttpServletRequest http) {
        return service.creer(request, CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT));
    }

    @PostMapping("/saisie-groupee")
    public SaisieGroupeeResponse saisieGroupee(@Valid @RequestBody SaisieGroupeeRequest request,
                                               HttpServletRequest http) {
        return service.saisieGroupee(request,
                CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT));
    }

    @PutMapping("/{id}")
    public NoteResponse update(@PathVariable Long id, @Valid @RequestBody NoteUpdateRequest request,
                               HttpServletRequest http) {
        return service.modifier(id, request, CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        service.supprimer(id);
    }

    @GetMapping("/{id}/historique")
    public List<NoteHistorique> history(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT);
        service.matiereAutorisee(service.trouver(id).getMatiereId(), user);
        return historique.findByNoteIdOrderByDateModificationDesc(id);
    }

    @GetMapping("/statistiques")
    public StatistiquesMatiere statistiques(@RequestParam Long matiereId, @RequestParam String annee,
                                            HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT);
        service.matiereAutorisee(matiereId, user);
        return service.statistiques(matiereId, annee);
    }

    /** Utilise par academic-service avant suppression d'une matiere ou d'un etudiant. */
    @GetMapping("/count")
    public long count(@RequestParam(required = false) Long matiereId, @RequestParam(required = false) Long etudiantId,
                      HttpServletRequest http) {
        CurrentUser.from(http);
        if (matiereId != null) {
            return notes.countByMatiereId(matiereId);
        }
        if (etudiantId != null) {
            return notes.countByEtudiantId(etudiantId);
        }
        return notes.count();
    }

    /** Appele par resultats-service lors de la publication / depublication. */
    @PostMapping("/verrouillage")
    public Map<String, Object> verrouillage(@Valid @RequestBody VerrouillageRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        int count = service.verrouiller(request.filiereId(), request.semestre(), request.anneeUniversitaire(),
                request.verrouille());
        return Map.of("notesConcernees", count, "verrouille", request.verrouille());
    }

    @GetMapping("/regle-calcul")
    public Map<String, Object> regle(HttpServletRequest http) {
        CurrentUser.from(http);
        return Map.of("poidsControle", calculator.getPoidsControle(),
                "poidsExamen", 1 - calculator.getPoidsControle(),
                "formule", "finale = max(CC x pCC + Examen x pEx, Rattrapage)");
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
