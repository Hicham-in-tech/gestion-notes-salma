package ma.ensa.notes.auth.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Comptes de demonstration crees au premier demarrage (base vide).
 * Les etudiantId correspondent aux etudiants inseres par academic-service (ids 1..8).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        add("admin", "admin@feg.ma", "Dounia Administratrice", "admin123", Role.ADMIN, null);
        add("prof.alami", "alami@feg.ma", "Youssef Alami", "prof123", Role.ENSEIGNANT, null);
        add("prof.bennani", "bennani@feg.ma", "Salma Bennani", "prof123", Role.ENSEIGNANT, null);
        add("jamila.alahian", "jamila.alahian@etu.feg.ma", "Jamila Alahian", "etudiant123", Role.ETUDIANT, 1L);
        add("omar.idrissi", "omar.idrissi@etu.feg.ma", "Omar Idrissi", "etudiant123", Role.ETUDIANT, 2L);
        log.info("Comptes de demonstration crees (admin/admin123, prof.alami/prof123, jamila.alahian/etudiant123)");
    }

    private void add(String username, String email, String nom, String password, Role role, Long etudiantId) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setEmail(email);
        u.setNomComplet(nom);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setEtudiantId(etudiantId);
        users.save(u);
    }
}
