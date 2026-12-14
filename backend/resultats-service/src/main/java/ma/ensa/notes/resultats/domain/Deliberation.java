package ma.ensa.notes.resultats.domain;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Regles de deliberation :
 *  - moyenne = somme(note x coefficient) / somme(coefficients)
 *  - ADMIS       : moyenne >= seuilValidation et aucune note < noteEliminatoire
 *  - AJOURNE     : moyenne < seuilAjourne
 *  - RATTRAPAGE  : tous les autres cas
 *  - INCOMPLET   : au moins une matiere sans note finale (moyenne non calculee)
 *  - Ligne : VALIDE si note >= seuilValidation, COMPENSE si semestre ADMIS, sinon NON_VALIDE
 */
@Component
public class Deliberation {

    private final double seuilValidation;
    private final double noteEliminatoire;
    private final double seuilAjourne;

    public Deliberation(@Value("${app.resultats.seuil-validation:10}") double seuilValidation,
                        @Value("${app.resultats.note-eliminatoire:5}") double noteEliminatoire,
                        @Value("${app.resultats.seuil-ajourne:7}") double seuilAjourne) {
        this.seuilValidation = seuilValidation;
        this.noteEliminatoire = noteEliminatoire;
        this.seuilAjourne = seuilAjourne;
    }

    public void deliberer(Resultat r, List<ResultatLigne> lignes) {
        boolean complet = !lignes.isEmpty() && lignes.stream().allMatch(l -> l.getNoteFinale() != null);
        r.setComplet(complet);
        if (!complet) {
            r.setMoyenne(null);
            r.setDecision(Decision.INCOMPLET);
            r.setMention(null);
            lignes.forEach(l -> l.setStatut(l.getNoteFinale() == null ? "NON_SAISIE" : statutLigne(l, false)));
            r.remplacerLignes(lignes);
            return;
        }
        double sommeCoef = lignes.stream().mapToDouble(ResultatLigne::getCoefficient).sum();
        double somme = lignes.stream().mapToDouble(l -> l.getNoteFinale() * l.getCoefficient()).sum();
        double moyenne = Math.round(somme / sommeCoef * 100) / 100.0;
        boolean eliminatoire = lignes.stream().anyMatch(l -> l.getNoteFinale() < noteEliminatoire);

        Decision decision;
        if (moyenne >= seuilValidation && !eliminatoire) {
            decision = Decision.ADMIS;
        } else if (moyenne < seuilAjourne) {
            decision = Decision.AJOURNE;
        } else {
            decision = Decision.RATTRAPAGE;
        }
        r.setMoyenne(moyenne);
        r.setDecision(decision);
        r.setMention(decision == Decision.ADMIS ? mention(moyenne) : null);
        lignes.forEach(l -> l.setStatut(statutLigne(l, decision == Decision.ADMIS)));
        r.remplacerLignes(lignes);
    }

    private String statutLigne(ResultatLigne l, boolean semestreAdmis) {
        if (l.getNoteFinale() >= seuilValidation) {
            return "VALIDE";
        }
        return semestreAdmis ? "COMPENSE" : "NON_VALIDE";
    }

    public static String mention(double moyenne) {
        if (moyenne >= 16) {
            return "Très bien";
        }
        if (moyenne >= 14) {
            return "Bien";
        }
        if (moyenne >= 12) {
            return "Assez bien";
        }
        return "Passable";
    }

    /** Rang par moyenne decroissante (ex aequo = meme rang), resultats complets uniquement. */
    public static void classer(List<Resultat> resultats) {
        List<Resultat> classes = resultats.stream().filter(r -> r.getMoyenne() != null)
                .sorted((a, b) -> Double.compare(b.getMoyenne(), a.getMoyenne())).toList();
        resultats.stream().filter(r -> r.getMoyenne() == null).forEach(r -> r.setRang(null));
        for (int i = 0; i < classes.size(); i++) {
            Resultat r = classes.get(i);
            boolean exAequo = i > 0 && Objects.equals(classes.get(i - 1).getMoyenne(), r.getMoyenne());
            r.setRang(exAequo ? classes.get(i - 1).getRang() : i + 1);
        }
    }
}
