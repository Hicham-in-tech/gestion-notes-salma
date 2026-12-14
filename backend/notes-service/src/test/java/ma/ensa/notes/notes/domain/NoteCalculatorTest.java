package ma.ensa.notes.notes.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class NoteCalculatorTest {

    private final NoteCalculator calculator = new NoteCalculator(0.4);

    @Test
    void ponderationControleExamen() {
        assertEquals(12.8, calculator.calculer(14.0, 12.0, null));
    }

    @Test
    void examenSeulSansControle() {
        assertEquals(11.5, calculator.calculer(null, 11.5, null));
    }

    @Test
    void rattrapageRetientLaMeilleureNote() {
        assertEquals(12.0, calculator.calculer(6.0, 7.0, 12.0));
        assertEquals(15.0, calculator.calculer(15.0, 15.0, 9.0));
    }

    @Test
    void controleSeulNePermetPasDeCalculer() {
        assertNull(calculator.calculer(13.0, null, null));
    }
}
