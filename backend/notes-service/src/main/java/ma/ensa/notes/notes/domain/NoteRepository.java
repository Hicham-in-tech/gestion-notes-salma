package ma.ensa.notes.notes.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NoteRepository extends JpaRepository<Note, Long> {

    Optional<Note> findByEtudiantIdAndMatiereIdAndAnneeUniversitaire(Long etudiantId, Long matiereId, String annee);

    long countByMatiereId(Long matiereId);

    long countByEtudiantId(Long etudiantId);

    List<Note> findByMatiereIdAndAnneeUniversitaire(Long matiereId, String annee);

    @Query("""
            select n from Note n
            where (:matiereId is null or n.matiereId = :matiereId)
              and (:etudiantId is null or n.etudiantId = :etudiantId)
              and (:filiereId is null or n.filiereId = :filiereId)
              and (:semestre is null or n.semestre = :semestre)
              and (:annee is null or n.anneeUniversitaire = :annee)
            order by n.matiereId, n.etudiantId
            """)
    List<Note> search(@Param("matiereId") Long matiereId, @Param("etudiantId") Long etudiantId,
                      @Param("filiereId") Long filiereId, @Param("semestre") String semestre,
                      @Param("annee") String annee);

    @Modifying
    @Query("""
            update Note n set n.verrouille = :verrouille
            where n.filiereId = :filiereId and n.semestre = :semestre and n.anneeUniversitaire = :annee
            """)
    int setVerrouillage(@Param("filiereId") Long filiereId, @Param("semestre") String semestre,
                        @Param("annee") String annee, @Param("verrouille") boolean verrouille);
}
