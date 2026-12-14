package ma.ensa.notes.auth.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ma.ensa.notes.auth.user.UserDtos.LoginRequest;
import ma.ensa.notes.auth.user.UserDtos.LoginResponse;
import ma.ensa.notes.auth.user.UserDtos.UserResponse;
import ma.ensa.notes.auth.web.ApiException;
import ma.ensa.notes.auth.web.CurrentUser;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        AppUser user = users.findByUsernameIgnoreCase(request.username().trim())
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Identifiants incorrects"));
        if (!user.isActif()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Compte desactive");
        }
        return new LoginResponse(jwt.issue(user), jwt.getTtlSeconds(), UserResponse.of(user));
    }

    @GetMapping("/me")
    public UserResponse me(HttpServletRequest request) {
        CurrentUser current = CurrentUser.from(request);
        return users.findById(current.id()).map(UserResponse::of)
                .orElseThrow(() -> ApiException.notFound("Utilisateur", current.id()));
    }
}
