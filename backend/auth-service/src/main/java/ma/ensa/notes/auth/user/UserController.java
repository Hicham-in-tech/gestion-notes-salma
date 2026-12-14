package ma.ensa.notes.auth.user;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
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
import ma.ensa.notes.auth.user.UserDtos.UserRequest;
import ma.ensa.notes.auth.user.UserDtos.UserResponse;
import ma.ensa.notes.auth.web.ApiException;
import ma.ensa.notes.auth.web.CurrentUser;

/** Gestion des comptes (reservee a l'administrateur). */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping
    public List<UserResponse> list(@RequestParam(required = false) Role role, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        List<AppUser> result = role == null ? users.findAllByOrderByRoleAscNomCompletAsc()
                : users.findByRoleOrderByNomComplet(role);
        return result.stream().map(UserResponse::of).toList();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        return UserResponse.of(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        if (users.existsByUsernameIgnoreCase(request.username())) {
            throw new ApiException(HttpStatus.CONFLICT, "Nom d'utilisateur deja utilise");
        }
        if (request.password() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mot de passe obligatoire a la creation");
        }
        AppUser user = new AppUser();
        apply(user, request);
        return UserResponse.of(users.save(user));
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserRequest request, HttpServletRequest http) {
        CurrentUser.from(http).require(CurrentUser.ADMIN);
        AppUser user = find(id);
        if (!user.getUsername().equalsIgnoreCase(request.username()) && users.existsByUsernameIgnoreCase(request.username())) {
            throw new ApiException(HttpStatus.CONFLICT, "Nom d'utilisateur deja utilise");
        }
        apply(user, request);
        return UserResponse.of(users.save(user));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, HttpServletRequest http) {
        CurrentUser current = CurrentUser.from(http).require(CurrentUser.ADMIN);
        if (id.equals(current.id())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Impossible de supprimer son propre compte");
        }
        users.delete(find(id));
    }

    private void apply(AppUser user, UserRequest request) {
        user.setUsername(request.username().trim());
        user.setEmail(request.email() == null || request.email().isBlank() ? null : request.email().trim());
        user.setNomComplet(request.nomComplet().trim());
        user.setRole(request.role());
        user.setEtudiantId(request.role() == Role.ETUDIANT ? request.etudiantId() : null);
        if (request.actif() != null) {
            user.setActif(request.actif());
        }
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(encoder.encode(request.password()));
        }
    }

    private AppUser find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Utilisateur", id));
    }
}
