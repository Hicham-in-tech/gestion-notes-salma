package ma.ensa.notes.academic.api;

import java.util.List;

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
import ma.ensa.notes.academic.api.Dtos.MatiereRequest;
import ma.ensa.notes.academic.api.Dtos.MatiereResponse;
import ma.ensa.notes.academic.client.RemoteClients;
import ma.ensa.notes.academic.domain.FiliereRepository;
import ma.ensa.notes.academic.domain.Matiere;
import ma.ensa.notes.academic.domain.MatiereRepository;
import ma.ensa.notes.academic.web.ApiException;
import ma.ensa.notes.academic.web.CurrentUser;

/** Gestion des matieres (objectif « Gerer les matieres »). */
@RestController
@RequestMapping("/api/matieres")
public class MatiereController {

    private final MatiereRepository matieres;
    private final FiliereRepository filieres;
    private final RemoteClients remote;

    public MatiereController(MatiereRepository matieres, FiliereRepository filieres, RemoteClients remote) {
        this.matieres = matieres;
        this.filieres = filieres;
        this.remote = remote;
    }

    @GetMapping
    public List<MatiereResponse> list(@RequestParam(required = false) Long filiereId,
                                      @RequestParam(required = false) String semestre,
                                      @RequestParam(required = false) Long enseignantId,
                                      HttpServletRequest http) {
        CurrentUser.from(http);
        return matieres.search(filiereId, blankToNull(semestre), enseignantId).stream()
                .map(MatiereResponse::of).toList();
    }

    @GetMapping("/{id}")
    public MatiereResponse get(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http);
        return MatiereResponse.of(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MatiereResponse create(@Valid @RequestBody MatiereRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        if (matieres.existsByCodeIgnoreCase(request.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "Code matiere deja utilise");
        }
        Matiere m = new Matiere();
        apply(m, request);
        return MatiereResponse.of(matieres.save(m));
    }

    @PutMapping("/{id}")
    public MatiereResponse update(@PathVariable Long id, @Valid @RequestBody MatiereRequest request,
                                  HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        Matiere m = find(id);
        if (!m.getCode().equalsIgnoreCase(request.code()) && matieres.existsByCodeIgnoreCase(request.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "Code matiere deja utilise");
        }
        apply(m, request);
        return MatiereResponse.of(matieres.save(m));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        Matiere m = find(id);
        if (remote.countNotes("matiereId", id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Des notes existent pour cette matiere : suppression impossible");
        }
        matieres.delete(m);
    }

    private void apply(Matiere m, MatiereRequest r) {
        m.setCode(r.code().trim().toUpperCase());
        m.setIntitule(r.intitule().trim());
        m.setCoefficient(r.coefficient());
        m.setSemestre(r.semestre());
        m.setFiliere(filieres.findById(r.filiereId()).orElseThrow(() -> ApiException.notFound("Filiere", r.filiereId())));
        m.setEnseignantId(r.enseignantId());
        m.setEnseignantNom(r.enseignantId() == null ? null : r.enseignantNom());
    }

    private Matiere find(Long id) {
        return matieres.findById(id).orElseThrow(() -> ApiException.notFound("Matiere", id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
