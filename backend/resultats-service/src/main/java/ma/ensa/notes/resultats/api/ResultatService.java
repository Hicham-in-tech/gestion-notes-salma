package ma.ensa.notes.resultats.api;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ma.ensa.notes.resultats.api.Dtos.OperationResponse;
import ma.ensa.notes.resultats.api.Dtos.SessionRequest;
import ma.ensa.notes.resultats.api.Dtos.Statistiques;
import ma.ensa.notes.resultats.client.RemoteClients;
import ma.ensa.notes.resultats.client.RemoteClients.EtudiantDto;
import ma.ensa.notes.resultats.client.RemoteClients.FiliereDto;
import ma.ensa.notes.resultats.client.RemoteClients.MatiereDto;
import ma.ensa.notes.resultats.client.RemoteClients.NoteDto;
import ma.ensa.notes.resultats.domain.Decision;
import ma.ensa.notes.resultats.domain.Deliberation;
import ma.ensa.notes.resultats.domain.Resultat;
import ma.ensa.notes.resultats.domain.ResultatLigne;
import ma.ensa.notes.resultats.domain.ResultatRepository;
import ma.ensa.notes.resultats.domain.Statut;
import ma.ensa.notes.resultats.web.ApiException;

@Service
public class ResultatService {

    private final ResultatRepository resultats;
    private final RemoteClients remote;
    private final Deliberation deliberation;

    public ResultatService(ResultatRepository resultats, RemoteClients remote, Deliberation deliberation) {
        this.resultats = resultats;
        this.remote = remote;
        this.deliberation = deliberation;
    }

    /**
     * Calcule (ou recalcule) les resultats d'une filiere pour un semestre.
     * Orchestration : academic-service (filiere, matieres, etudiants) + notes-service (notes finales).
     */
    @Transactional
    public OperationResponse calculer(SessionRequest s) {
        List<Resultat> existants = session(s);
        if (existants.stream().anyMatch(r -> r.getStatut() == Statut.PUBLIE)) {
            throw new ApiException(HttpStatus.CONFLICT, "Resultats deja publies : depubliez-les avant de recalculer");
        }
        FiliereDto filiere = remote.filiere(s.filiereId());
        List<MatiereDto> matieres = remote.matieres(s.filiereId(), s.semestre());
        if (matieres.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Aucune matiere pour " + filiere.code() + " / " + s.semestre());
        }
        List<EtudiantDto> etudiants = remote.etudiants(s.filiereId());
        Map<String, Double> notes = remote.notes(s.filiereId(), s.semestre(), s.anneeUniversitaire()).stream()
                .filter(n -> n.noteFinale() != null)
                .collect(Collectors.toMap(n -> n.etudiantId() + ":" + n.matiereId(), NoteDto::noteFinale, (a, b) -> a));
        Map<Long, Resultat> parEtudiant = existants.stream()
                .collect(Collectors.toMap(Resultat::getEtudiantId, Function.identity()));

        List<Resultat> calcules = new ArrayList<>();
        Instant maintenant = Instant.now();
        for (EtudiantDto e : etudiants) {
            Resultat r = parEtudiant.remove(e.id());
            if (r == null) {
                r = new Resultat();
                r.setEtudiantId(e.id());
            }
            r.setCne(e.cne());
            r.setEtudiantNom(e.nom() + " " + e.prenom());
            r.setFiliereId(filiere.id());
            r.setFiliereCode(filiere.code());
            r.setFiliereNom(filiere.nom());
            r.setSemestre(s.semestre());
            r.setAnneeUniversitaire(s.anneeUniversitaire());
            r.setStatut(Statut.BROUILLON);
            r.setDateCalcul(maintenant);
            List<ResultatLigne> lignes = matieres.stream()
                    .map(m -> new ResultatLigne(m.id(), m.code(), m.intitule(), m.coefficient(),
                            notes.get(e.id() + ":" + m.id())))
                    .collect(Collectors.toCollection(ArrayList::new));
            deliberation.deliberer(r, lignes);
            calcules.add(r);
        }
        // Etudiants qui ne sont plus dans la filiere : anciens brouillons supprimes
        resultats.deleteAll(parEtudiant.values());
        Deliberation.classer(calcules);
        resultats.saveAll(calcules);

        long incomplets = calcules.stream().filter(r -> !r.isComplet()).count();
        return new OperationResponse("CALCUL", calcules.size(), (int) incomplets,
                calcules.size() + " resultat(s) calcule(s)" + (incomplets > 0 ? ", " + incomplets + " incomplet(s)" : ""));
    }

    @Transactional
    public OperationResponse publier(SessionRequest s, String username) {
        List<Resultat> liste = session(s);
        if (liste.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Aucun resultat calcule pour cette session");
        }
        long incomplets = liste.stream().filter(r -> !r.isComplet()).count();
        if (incomplets > 0 && !Boolean.TRUE.equals(s.force())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    incomplets + " resultat(s) incomplet(s) : completez les notes ou publiez avec force=true");
        }
        remote.verrouiller(s.filiereId(), s.semestre(), s.anneeUniversitaire(), true);
        Instant maintenant = Instant.now();
        liste.forEach(r -> {
            r.setStatut(Statut.PUBLIE);
            r.setDatePublication(maintenant);
            r.setPubliePar(username);
        });
        resultats.saveAll(liste);
        return new OperationResponse("PUBLICATION", liste.size(), (int) incomplets, liste.size() + " resultat(s) publie(s)");
    }

    @Transactional
    public OperationResponse depublier(SessionRequest s) {
        List<Resultat> liste = session(s);
        remote.verrouiller(s.filiereId(), s.semestre(), s.anneeUniversitaire(), false);
        liste.forEach(r -> {
            r.setStatut(Statut.BROUILLON);
            r.setDatePublication(null);
            r.setPubliePar(null);
        });
        resultats.saveAll(liste);
        return new OperationResponse("DEPUBLICATION", liste.size(), 0, liste.size() + " resultat(s) repasse(s) en brouillon");
    }

    public Statistiques statistiques(Long filiereId, String semestre, String annee) {
        List<Resultat> liste = resultats.findByFiliereIdAndSemestreAndAnneeUniversitaire(filiereId, semestre, annee);
        List<Double> moyennes = liste.stream().map(Resultat::getMoyenne).filter(Objects::nonNull).toList();
        Map<String, Long> mentions = new LinkedHashMap<>();
        for (String m : List.of("Très bien", "Bien", "Assez bien", "Passable")) {
            mentions.put(m, liste.stream().filter(r -> m.equals(r.getMention())).count());
        }
        long admis = count(liste, Decision.ADMIS);
        long evalues = moyennes.size();
        Statut statut = liste.isEmpty() ? null
                : liste.stream().allMatch(r -> r.getStatut() == Statut.PUBLIE) ? Statut.PUBLIE : Statut.BROUILLON;
        return new Statistiques(liste.size(), admis, count(liste, Decision.RATTRAPAGE), count(liste, Decision.AJOURNE),
                count(liste, Decision.INCOMPLET),
                moyennes.isEmpty() ? null : round(moyennes.stream().mapToDouble(Double::doubleValue).average().orElse(0)),
                moyennes.stream().max(Double::compare).orElse(null),
                moyennes.stream().min(Double::compare).orElse(null),
                evalues == 0 ? null : round(100.0 * admis / evalues), mentions, statut);
    }

    private List<Resultat> session(SessionRequest s) {
        return resultats.findByFiliereIdAndSemestreAndAnneeUniversitaire(s.filiereId(), s.semestre(),
                s.anneeUniversitaire());
    }

    private static long count(List<Resultat> liste, Decision d) {
        return liste.stream().filter(r -> r.getDecision() == d).count();
    }

    private static Double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
