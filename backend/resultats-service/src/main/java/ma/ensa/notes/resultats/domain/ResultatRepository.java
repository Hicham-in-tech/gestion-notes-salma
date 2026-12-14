package ma.ensa.notes.resultats.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResultatRepository extends JpaRepository<Resultat, Long> {

    Optional<Resultat> findByEtudiantIdAndSemestreAndAnneeUniversitaire(Long etudiantId, String semestre, String annee);

    List<Resultat> findByFiliereIdAndSemestreAndAnneeUniversitaire(Long filiereId, String semestre, String annee);

    List<Resultat> findByEtudiantIdAndStatutOrderByAnneeUniversitaireDescSemestreDesc(Long etudiantId, Statut statut);

    @Query("""
            select r from Resultat r
            where (:filiereId is null or r.filiereId = :filiereId)
              and (:semestre is null or r.semestre = :semestre)
              and (:annee is null or r.anneeUniversitaire = :annee)
              and (:statut is null or r.statut = :statut)
            order by r.anneeUniversitaire desc, r.filiereCode, r.semestre,
                     case when r.rang is null then 1 else 0 end, r.rang, r.etudiantNom
            """)
    List<Resultat> search(@Param("filiereId") Long filiereId, @Param("semestre") String semestre,
                          @Param("annee") String annee, @Param("statut") Statut statut);
}
