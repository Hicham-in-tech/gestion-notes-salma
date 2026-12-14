package ma.ensa.notes.academic.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatiereRepository extends JpaRepository<Matiere, Long> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByFiliereId(Long filiereId);

    @Query("""
            select m from Matiere m
            where (:filiereId is null or m.filiere.id = :filiereId)
              and (:semestre is null or m.semestre = :semestre)
              and (:enseignantId is null or m.enseignantId = :enseignantId)
            order by m.filiere.code, m.semestre, m.code
            """)
    List<Matiere> search(@Param("filiereId") Long filiereId, @Param("semestre") String semestre,
                         @Param("enseignantId") Long enseignantId);
}
