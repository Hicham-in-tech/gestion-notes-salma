package ma.ensa.notes.resultats.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Resultat semestriel d'un etudiant (moyenne ponderee, decision, mention, rang). */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"etudiantId", "semestre", "anneeUniversitaire"}))
public class Resultat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long etudiantId;

    @Column(length = 20)
    private String cne;

    @Column(length = 170)
    private String etudiantNom;

    @Column(nullable = false)
    private Long filiereId;

    @Column(length = 20)
    private String filiereCode;

    @Column(length = 150)
    private String filiereNom;

    @Column(nullable = false, length = 3)
    private String semestre;

    @Column(nullable = false, length = 9)
    private String anneeUniversitaire;

    private Double moyenne;

    @Column(length = 20)
    private String mention;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Decision decision;

    private Integer rang;

    private boolean complet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut = Statut.BROUILLON;

    private Instant dateCalcul;
    private Instant datePublication;

    @Column(length = 80)
    private String publiePar;

    @OneToMany(mappedBy = "resultat", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("matiereCode")
    private List<ResultatLigne> lignes = new ArrayList<>();

    public void remplacerLignes(List<ResultatLigne> nouvelles) {
        lignes.clear();
        nouvelles.forEach(l -> {
            l.setResultat(this);
            lignes.add(l);
        });
    }

    public Long getId() { return id; }
    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }
    public String getCne() { return cne; }
    public void setCne(String cne) { this.cne = cne; }
    public String getEtudiantNom() { return etudiantNom; }
    public void setEtudiantNom(String etudiantNom) { this.etudiantNom = etudiantNom; }
    public Long getFiliereId() { return filiereId; }
    public void setFiliereId(Long filiereId) { this.filiereId = filiereId; }
    public String getFiliereCode() { return filiereCode; }
    public void setFiliereCode(String filiereCode) { this.filiereCode = filiereCode; }
    public String getFiliereNom() { return filiereNom; }
    public void setFiliereNom(String filiereNom) { this.filiereNom = filiereNom; }
    public String getSemestre() { return semestre; }
    public void setSemestre(String semestre) { this.semestre = semestre; }
    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public void setAnneeUniversitaire(String anneeUniversitaire) { this.anneeUniversitaire = anneeUniversitaire; }
    public Double getMoyenne() { return moyenne; }
    public void setMoyenne(Double moyenne) { this.moyenne = moyenne; }
    public String getMention() { return mention; }
    public void setMention(String mention) { this.mention = mention; }
    public Decision getDecision() { return decision; }
    public void setDecision(Decision decision) { this.decision = decision; }
    public Integer getRang() { return rang; }
    public void setRang(Integer rang) { this.rang = rang; }
    public boolean isComplet() { return complet; }
    public void setComplet(boolean complet) { this.complet = complet; }
    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }
    public Instant getDateCalcul() { return dateCalcul; }
    public void setDateCalcul(Instant dateCalcul) { this.dateCalcul = dateCalcul; }
    public Instant getDatePublication() { return datePublication; }
    public void setDatePublication(Instant datePublication) { this.datePublication = datePublication; }
    public String getPubliePar() { return publiePar; }
    public void setPubliePar(String publiePar) { this.publiePar = publiePar; }
    public List<ResultatLigne> getLignes() { return lignes; }
}
