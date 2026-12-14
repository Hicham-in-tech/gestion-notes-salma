package ma.ensa.notes.notes.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Note d'un etudiant dans une matiere pour une annee universitaire.
 * filiereId et semestre sont recopies depuis academic-service (denormalisation
 * volontaire : chaque microservice possede sa propre base).
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"etudiantId", "matiereId", "anneeUniversitaire"}),
        indexes = @Index(columnList = "filiereId, semestre, anneeUniversitaire"))
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long etudiantId;

    @Column(nullable = false)
    private Long matiereId;

    @Column(nullable = false)
    private Long filiereId;

    @Column(nullable = false, length = 3)
    private String semestre;

    @Column(nullable = false, length = 9)
    private String anneeUniversitaire;

    private Double noteControle;
    private Double noteExamen;
    private Double noteRattrapage;

    /** Calculee par NoteCalculator, jamais saisie directement. */
    private Double noteFinale;

    /** Vrai lorsque les resultats du semestre sont publies. */
    private boolean verrouille;

    @Column(length = 80)
    private String saisiePar;

    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }
    public Long getMatiereId() { return matiereId; }
    public void setMatiereId(Long matiereId) { this.matiereId = matiereId; }
    public Long getFiliereId() { return filiereId; }
    public void setFiliereId(Long filiereId) { this.filiereId = filiereId; }
    public String getSemestre() { return semestre; }
    public void setSemestre(String semestre) { this.semestre = semestre; }
    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public void setAnneeUniversitaire(String anneeUniversitaire) { this.anneeUniversitaire = anneeUniversitaire; }
    public Double getNoteControle() { return noteControle; }
    public void setNoteControle(Double noteControle) { this.noteControle = noteControle; }
    public Double getNoteExamen() { return noteExamen; }
    public void setNoteExamen(Double noteExamen) { this.noteExamen = noteExamen; }
    public Double getNoteRattrapage() { return noteRattrapage; }
    public void setNoteRattrapage(Double noteRattrapage) { this.noteRattrapage = noteRattrapage; }
    public Double getNoteFinale() { return noteFinale; }
    public void setNoteFinale(Double noteFinale) { this.noteFinale = noteFinale; }
    public boolean isVerrouille() { return verrouille; }
    public void setVerrouille(boolean verrouille) { this.verrouille = verrouille; }
    public String getSaisiePar() { return saisiePar; }
    public void setSaisiePar(String saisiePar) { this.saisiePar = saisiePar; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
