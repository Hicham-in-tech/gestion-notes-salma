package ma.ensa.notes.notes.domain;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Regle de calcul de la note finale d'une matiere :
 *   normale = CC x poidsControle + Examen x (1 - poidsControle)   (Examen seul si pas de CC)
 *   finale  = max(normale, rattrapage)                          si une note de rattrapage existe
 */
@Component
public class NoteCalculator {

    private final double poidsControle;

    public NoteCalculator(@Value("${app.notes.poids-controle:0.4}") double poidsControle) {
        this.poidsControle = poidsControle;
    }

    public double getPoidsControle() {
        return poidsControle;
    }

    public Double calculer(Double controle, Double examen, Double rattrapage) {
        Double normale = null;
        if (examen != null) {
            normale = controle == null ? examen : controle * poidsControle + examen * (1 - poidsControle);
        }
        Double finale = normale;
        if (rattrapage != null) {
            finale = normale == null ? rattrapage : Math.max(normale, rattrapage);
        }
        return finale == null ? null : Math.round(finale * 100) / 100.0;
    }
}
