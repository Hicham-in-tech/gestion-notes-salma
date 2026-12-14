package ma.ensa.notes.notes.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Trace de chaque modification d'une note (audit). */
@Entity
public class NoteHistorique {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long noteId;

    @Column(length = 200)
    private String anciennesValeurs;

    @Column(length = 200)
    private String nouvellesValeurs;

    @Column(length = 255)
    private String motif;

    @Column(length = 80)
    private String modifiePar;

    private Instant dateModification = Instant.now();

    protected NoteHistorique() {
    }

    public NoteHistorique(Long noteId, String anciennesValeurs, String nouvellesValeurs, String motif, String modifiePar) {
        this.noteId = noteId;
        this.anciennesValeurs = anciennesValeurs;
        this.nouvellesValeurs = nouvellesValeurs;
        this.motif = motif;
        this.modifiePar = modifiePar;
    }

    public Long getId() { return id; }
    public Long getNoteId() { return noteId; }
    public String getAnciennesValeurs() { return anciennesValeurs; }
    public String getNouvellesValeurs() { return nouvellesValeurs; }
    public String getMotif() { return motif; }
    public String getModifiePar() { return modifiePar; }
    public Instant getDateModification() { return dateModification; }
}
