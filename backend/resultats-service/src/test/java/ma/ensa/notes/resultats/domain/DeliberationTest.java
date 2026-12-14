package ma.ensa.notes.resultats.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class DeliberationTest {

    private final Deliberation deliberation = new Deliberation(10, 5, 7);

    private Resultat deliberer(Double... notes) {
        List<ResultatLigne> lignes = new ArrayList<>();
        double[] coefs = {3, 2, 1};
        for (int i = 0; i < notes.length; i++) {
            lignes.add(new ResultatLigne((long) i, "M" + i, "Matiere " + i, coefs[i], notes[i]));
        }
        Resultat r = new Resultat();
        deliberation.deliberer(r, lignes);
        return r;
    }

    @Test
    void moyennePondereeEtAdmisAvecMention() {
        Resultat r = deliberer(16.0, 13.0, 10.0); // (48 + 26 + 10) / 6 = 14
        assertEquals(14.0, r.getMoyenne());
        assertEquals(Decision.ADMIS, r.getDecision());
        assertEquals("Bien", r.getMention());
        assertEquals("Très bien", Deliberation.mention(16.5));
    }

    @Test
    void noteEliminatoireEnvoieAuRattrapage() {
        Resultat r = deliberer(14.0, 14.0, 4.0); // moyenne 12 mais 4 < 5
        assertEquals(Decision.RATTRAPAGE, r.getDecision());
        assertNull(r.getMention());
    }

    @Test
    void compensationDUneMatiereNonValidee() {
        Resultat r = deliberer(13.0, 8.0, 12.0); // (39 + 16 + 12) / 6 = 11.17
        assertEquals(Decision.ADMIS, r.getDecision());
        assertEquals("COMPENSE", r.getLignes().get(1).getStatut());
    }

    @Test
    void moyenneFaibleAjourne() {
        assertEquals(Decision.AJOURNE, deliberer(5.0, 6.0, 6.0).getDecision());
    }

    @Test
    void noteManquanteDonneIncomplet() {
        Resultat r = deliberer(15.0, null, 12.0);
        assertFalse(r.isComplet());
        assertEquals(Decision.INCOMPLET, r.getDecision());
        assertEquals("NON_SAISIE", r.getLignes().get(1).getStatut());
    }

    @Test
    void classementAvecExAequo() {
        Resultat a = deliberer(15.0, 15.0, 15.0);
        Resultat b = deliberer(12.0, 12.0, 12.0);
        Resultat c = deliberer(15.0, 15.0, 15.0);
        Resultat d = deliberer(null, 10.0, 10.0);
        Deliberation.classer(List.of(a, b, c, d));
        assertEquals(1, a.getRang());
        assertEquals(1, c.getRang());
        assertEquals(3, b.getRang());
        assertNull(d.getRang());
    }
}
