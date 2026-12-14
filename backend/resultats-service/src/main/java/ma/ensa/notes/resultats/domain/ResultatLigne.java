package ma.ensa.notes.resultats.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Detail par matiere d'un resultat semestriel. */
@Entity
public class ResultatLigne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "resultat_id")
    private Resultat resultat;

    private Long matiereId;

    @Column(length = 20)
    private String matiereCode;

    @Column(length = 150)
    private String intitule;

    private double coefficient;

    private Double noteFinale;

    /** VALIDE, COMPENSE, NON_VALIDE ou NON_SAISIE */
    @Column(length = 20)
    private String statut;

    protected ResultatLigne() {
    }

    public ResultatLigne(Long matiereId, String matiereCode, String intitule, double coefficient, Double noteFinale) {
        this.matiereId = matiereId;
        this.matiereCode = matiereCode;
        this.intitule = intitule;
        this.coefficient = coefficient;
        this.noteFinale = noteFinale;
    }

    public Long getId() { return id; }
    Resultat getResultat() { return resultat; }
    void setResultat(Resultat resultat) { this.resultat = resultat; }
    public Long getMatiereId() { return matiereId; }
    public String getMatiereCode() { return matiereCode; }
    public String getIntitule() { return intitule; }
    public double getCoefficient() { return coefficient; }
    public Double getNoteFinale() { return noteFinale; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}
