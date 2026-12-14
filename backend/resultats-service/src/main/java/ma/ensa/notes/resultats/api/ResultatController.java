package ma.ensa.notes.resultats.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ma.ensa.notes.resultats.api.Dtos.OperationResponse;
import ma.ensa.notes.resultats.api.Dtos.ResultatResponse;
import ma.ensa.notes.resultats.api.Dtos.SessionRequest;
import ma.ensa.notes.resultats.api.Dtos.Statistiques;
import ma.ensa.notes.resultats.domain.Resultat;
import ma.ensa.notes.resultats.domain.ResultatRepository;
import ma.ensa.notes.resultats.domain.Statut;
import ma.ensa.notes.resultats.web.ApiException;
import ma.ensa.notes.resultats.web.CurrentUser;

/** Calcul des moyennes, deliberation, consultation et publication des resultats. */
@RestController
@RequestMapping("/api/resultats")
public class ResultatController {

    private final ResultatService service;
    private final ResultatRepository resultats;

    public ResultatController(ResultatService service, ResultatRepository resultats) {
        this.service = service;
        this.resultats = resultats;
    }

    @GetMapping
    public List<ResultatResponse> list(@RequestParam(required = false) Long filiereId,
                                       @RequestParam(required = false) String semestre,
                                       @RequestParam(required = false) String annee,
                                       @RequestParam(required = false) Statut statut,
                                       HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT);
        return resultats.search(filiereId, blank(semestre), blank(annee), statut).stream()
                .map(ResultatResponse::of).toList();
    }

    /** Resultats publies de l'etudiant connecte. */
    @GetMapping("/me")
    public List<ResultatResponse> mine(HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http).require(CurrentUser.ETUDIANT);
        if (user.etudiantId() == null) {
            return List.of();
        }
        return resultats.findByEtudiantIdAndStatutOrderByAnneeUniversitaireDescSemestreDesc(user.etudiantId(),
                Statut.PUBLIE).stream().map(ResultatResponse::of).toList();
    }

    @GetMapping("/{id}")
    public ResultatResponse get(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http);
        Resultat r = resultats.findById(id).orElseThrow(() -> ApiException.notFound("Resultat", id));
        if (user.is(CurrentUser.ETUDIANT)
                && (!r.getEtudiantId().equals(user.etudiantId()) || r.getStatut() != Statut.PUBLIE)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Resultat introuvable : " + id);
        }
        return ResultatResponse.of(r);
    }

    @PostMapping("/calculer")
    public OperationResponse calculer(@Valid @RequestBody SessionRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        return service.calculer(request);
    }

    @PostMapping("/publier")
    public OperationResponse publier(@Valid @RequestBody SessionRequest request, HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http).require(CurrentUser.ADMIN);
        return service.publier(request, user.username());
    }

    @PostMapping("/depublier")
    public OperationResponse depublier(@Valid @RequestBody SessionRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        return service.depublier(request);
    }

    @GetMapping("/statistiques")
    public Statistiques statistiques(@RequestParam Long filiereId, @RequestParam String semestre,
                                     @RequestParam String annee, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT);
        return service.statistiques(filiereId, semestre, annee);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        Resultat r = resultats.findById(id).orElseThrow(() -> ApiException.notFound("Resultat", id));
        if (r.getStatut() == Statut.PUBLIE) {
            throw new ApiException(HttpStatus.CONFLICT, "Impossible de supprimer un resultat publie");
        }
        resultats.delete(r);
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
