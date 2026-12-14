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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ma.ensa.notes.academic.api.Dtos.FiliereRequest;
import ma.ensa.notes.academic.api.Dtos.FiliereResponse;
import ma.ensa.notes.academic.domain.EtudiantRepository;
import ma.ensa.notes.academic.domain.Filiere;
import ma.ensa.notes.academic.domain.FiliereRepository;
import ma.ensa.notes.academic.domain.MatiereRepository;
import ma.ensa.notes.academic.web.ApiException;
import ma.ensa.notes.academic.web.CurrentUser;

@RestController
@RequestMapping("/api/filieres")
public class FiliereController {

    private final FiliereRepository filieres;
    private final MatiereRepository matieres;
    private final EtudiantRepository etudiants;

    public FiliereController(FiliereRepository filieres, MatiereRepository matieres, EtudiantRepository etudiants) {
        this.filieres = filieres;
        this.matieres = matieres;
        this.etudiants = etudiants;
    }

    @GetMapping
    public List<FiliereResponse> list(HttpServletRequest http) {
        CurrentUser.from(http);
        return filieres.findAllByOrderByCode().stream().map(FiliereResponse::of).toList();
    }

    @GetMapping("/{id}")
    public FiliereResponse get(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http);
        return FiliereResponse.of(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FiliereResponse create(@Valid @RequestBody FiliereRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        if (filieres.existsByCodeIgnoreCase(request.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "Code filiere deja utilise");
        }
        Filiere f = new Filiere();
        apply(f, request);
        return FiliereResponse.of(filieres.save(f));
    }

    @PutMapping("/{id}")
    public FiliereResponse update(@PathVariable Long id, @Valid @RequestBody FiliereRequest request,
                                  HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        Filiere f = find(id);
        if (!f.getCode().equalsIgnoreCase(request.code()) && filieres.existsByCodeIgnoreCase(request.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "Code filiere deja utilise");
        }
        apply(f, request);
        return FiliereResponse.of(filieres.save(f));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        if (matieres.existsByFiliereId(id) || etudiants.existsByFiliereId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Filiere utilisee par des matieres ou des etudiants");
        }
        filieres.delete(find(id));
    }

    private void apply(Filiere f, FiliereRequest r) {
        f.setCode(r.code().trim().toUpperCase());
        f.setNom(r.nom().trim());
        f.setDepartement(r.departement());
    }

    private Filiere find(Long id) {
        return filieres.findById(id).orElseThrow(() -> ApiException.notFound("Filiere", id));
    }
}
