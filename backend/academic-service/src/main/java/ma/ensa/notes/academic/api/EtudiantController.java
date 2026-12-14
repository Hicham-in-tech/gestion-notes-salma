package ma.ensa.notes.academic.api;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import org.springframework.web.client.RestClientException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ma.ensa.notes.academic.api.Dtos.EtudiantRequest;
import ma.ensa.notes.academic.api.Dtos.EtudiantResponse;
import ma.ensa.notes.academic.client.RemoteClients;
import ma.ensa.notes.academic.domain.Etudiant;
import ma.ensa.notes.academic.domain.EtudiantRepository;
import ma.ensa.notes.academic.domain.FiliereRepository;
import ma.ensa.notes.academic.web.ApiException;
import ma.ensa.notes.academic.web.CurrentUser;

@RestController
@RequestMapping("/api/etudiants")
public class EtudiantController {

    private static final Logger log = LoggerFactory.getLogger(EtudiantController.class);

    private final EtudiantRepository etudiants;
    private final FiliereRepository filieres;
    private final RemoteClients remote;

    public EtudiantController(EtudiantRepository etudiants, FiliereRepository filieres, RemoteClients remote) {
        this.etudiants = etudiants;
        this.filieres = filieres;
        this.remote = remote;
    }

    @GetMapping
    public List<EtudiantResponse> list(@RequestParam(required = false) Long filiereId,
                                       @RequestParam(required = false) String q, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN, CurrentUser.ENSEIGNANT);
        return etudiants.rechercher(filiereId, q).stream()
                .map(EtudiantResponse::of).toList();
    }

    @GetMapping("/me")
    public EtudiantResponse me(HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http).require(CurrentUser.ETUDIANT);
        if (user.etudiantId() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Aucun dossier etudiant lie a ce compte");
        }
        return EtudiantResponse.of(find(user.etudiantId()));
    }

    @GetMapping("/{id}")
    public EtudiantResponse get(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser user = CurrentUser.from(http);
        if (user.is(CurrentUser.ETUDIANT) && !id.equals(user.etudiantId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Acces limite a votre propre dossier");
        }
        return EtudiantResponse.of(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtudiantResponse create(@Valid @RequestBody EtudiantRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        if (etudiants.existsByCneIgnoreCase(request.cne())) {
            throw new ApiException(HttpStatus.CONFLICT, "CNE deja enregistre");
        }
        Etudiant e = new Etudiant();
        apply(e, request);
        e = etudiants.save(e);

        if (Boolean.TRUE.equals(request.creerCompte())) {
            // Communication inter-services : creation du compte dans auth-service
            try {
                RemoteClients.UserCreated account = remote.createStudentAccount(e.getCne().toLowerCase(),
                        e.getEmail(), e.getPrenom() + " " + e.getNom(), e.getCne(), e.getId());
                e.setUserId(account.id());
                e = etudiants.save(e);
            } catch (RestClientException ex) {
                log.warn("Compte etudiant non cree pour {} : {}", e.getCne(), ex.getMessage());
            }
        }
        return EtudiantResponse.of(e);
    }

    @PutMapping("/{id}")
    public EtudiantResponse update(@PathVariable Long id, @Valid @RequestBody EtudiantRequest request,
                                   HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        Etudiant e = find(id);
        if (!e.getCne().equalsIgnoreCase(request.cne()) && etudiants.existsByCneIgnoreCase(request.cne())) {
            throw new ApiException(HttpStatus.CONFLICT, "CNE deja enregistre");
        }
        apply(e, request);
        return EtudiantResponse.of(etudiants.save(e));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        Etudiant e = find(id);
        if (remote.countNotes("etudiantId", id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet etudiant possede des notes : suppression impossible");
        }
        if (e.getUserId() != null) {
            try {
                remote.deleteAccount(e.getUserId());
            } catch (RestClientException ex) {
                log.warn("Compte {} non supprime : {}", e.getUserId(), ex.getMessage());
            }
        }
        etudiants.delete(e);
    }

    private void apply(Etudiant e, EtudiantRequest r) {
        e.setCne(r.cne().trim().toUpperCase());
        e.setNom(r.nom().trim().toUpperCase());
        e.setPrenom(r.prenom().trim());
        e.setEmail(r.email() == null || r.email().isBlank() ? null : r.email().trim());
        e.setDateNaissance(r.dateNaissance());
        e.setFiliere(filieres.findById(r.filiereId()).orElseThrow(() -> ApiException.notFound("Filiere", r.filiereId())));
        e.setPromotion(r.promotion());
    }

    private Etudiant find(Long id) {
        return etudiants.findById(id).orElseThrow(() -> ApiException.notFound("Etudiant", id));
    }
}
