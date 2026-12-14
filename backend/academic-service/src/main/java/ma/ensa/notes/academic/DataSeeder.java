package ma.ensa.notes.academic;

import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import ma.ensa.notes.academic.domain.Etudiant;
import ma.ensa.notes.academic.domain.EtudiantRepository;
import ma.ensa.notes.academic.domain.Filiere;
import ma.ensa.notes.academic.domain.FiliereRepository;
import ma.ensa.notes.academic.domain.Matiere;
import ma.ensa.notes.academic.domain.MatiereRepository;

/**
 * Jeu de donnees de demonstration (base vide uniquement).
 * Enseignants : id 2 = prof.alami, id 3 = prof.bennani (auth-service).
 * Etudiants 1 et 2 sont lies aux comptes jamila.alahian et omar.idrissi.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final FiliereRepository filieres;
    private final MatiereRepository matieres;
    private final EtudiantRepository etudiants;

    public DataSeeder(FiliereRepository filieres, MatiereRepository matieres, EtudiantRepository etudiants) {
        this.filieres = filieres;
        this.matieres = matieres;
        this.etudiants = etudiants;
    }

    @Override
    public void run(String... args) {
        if (filieres.count() > 0) {
            return;
        }
        Filiere gemd = filiere("GEMD", "Gestion Ebusiness et Marketing Digital", "Gestion");
        Filiere gfc = filiere("GFC", "Gestion Financière et Comptable", "Gestion");

        matiere("GEMD101", "Marketing digital", 3, "S1", gemd, 2L, "Youssef Alami");
        matiere("GEMD102", "E-commerce et modèles d'affaires", 3, "S1", gemd, 2L, "Youssef Alami");
        matiere("GEMD103", "Statistiques appliquées", 2, "S1", gemd, 3L, "Salma Bennani");
        matiere("GEMD104", "Systèmes d'information", 2, "S1", gemd, 3L, "Salma Bennani");
        matiere("GEMD105", "Anglais des affaires", 1, "S1", gemd, null, null);
        matiere("GEMD201", "Webmarketing et SEO", 3, "S2", gemd, 2L, "Youssef Alami");
        matiere("GFC101", "Comptabilité générale", 3, "S1", gfc, 3L, "Salma Bennani");
        matiere("GFC102", "Mathématiques financières", 2, "S1", gfc, null, null);

        etudiant("R130045871", "ALAHIAN", "Jamila", gemd, LocalDate.of(2004, 3, 12));
        etudiant("R130077412", "IDRISSI", "Omar", gemd, LocalDate.of(2003, 11, 2));
        etudiant("R130012398", "EL AMRANI", "Salma", gemd, LocalDate.of(2004, 6, 25));
        etudiant("R130098123", "BOUDOUCH", "Hicham", gemd, LocalDate.of(2003, 1, 9));
        etudiant("R130066540", "LOULIDA", "Yasmine", gemd, LocalDate.of(2004, 9, 30));
        etudiant("R130033219", "OUAZZANI", "Karim", gemd, LocalDate.of(2002, 12, 18));
        etudiant("R130054721", "BERRADA", "Nadia", gfc, LocalDate.of(2004, 4, 4));
        etudiant("R130021987", "TAZI", "Mehdi", gfc, LocalDate.of(2003, 7, 21));
    }

    private Filiere filiere(String code, String nom, String departement) {
        Filiere f = new Filiere();
        f.setCode(code);
        f.setNom(nom);
        f.setDepartement(departement);
        return filieres.save(f);
    }

    private void matiere(String code, String intitule, double coef, String semestre, Filiere f, Long ensId, String ensNom) {
        Matiere m = new Matiere();
        m.setCode(code);
        m.setIntitule(intitule);
        m.setCoefficient(coef);
        m.setSemestre(semestre);
        m.setFiliere(f);
        m.setEnseignantId(ensId);
        m.setEnseignantNom(ensNom);
        matieres.save(m);
    }

    private void etudiant(String cne, String nom, String prenom, Filiere f, LocalDate naissance) {
        Etudiant e = new Etudiant();
        e.setCne(cne);
        e.setNom(nom);
        e.setPrenom(prenom);
        e.setEmail(prenom.toLowerCase() + "." + nom.toLowerCase().replace(" ", "") + "@etu.feg.ma");
        e.setFiliere(f);
        e.setDateNaissance(naissance);
        e.setPromotion("2025/2026");
        if (cne.equals("R130045871")) {
            e.setUserId(4L);
        } else if (cne.equals("R130077412")) {
            e.setUserId(5L);
        }
        etudiants.save(e);
    }
}
