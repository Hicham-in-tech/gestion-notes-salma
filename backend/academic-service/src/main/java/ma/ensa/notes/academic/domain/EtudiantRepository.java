package ma.ensa.notes.academic.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    boolean existsByCneIgnoreCase(String cne);

    boolean existsByFiliereId(Long filiereId);

    @Query("""
            select e from Etudiant e
            where (:filiereId is null or e.filiere.id = :filiereId)
              and (lower(e.nom) like :motif or lower(e.prenom) like :motif or lower(e.cne) like :motif)
            order by e.nom, e.prenom
            """)
    List<Etudiant> search(@Param("filiereId") Long filiereId, @Param("motif") String motif);

    /** Recherche par nom, prenom ou CNE (motif toujours non null : evite le typage bytea de PostgreSQL). */
    default List<Etudiant> rechercher(Long filiereId, String q) {
        String motif = q == null || q.isBlank() ? "%" : "%" + q.trim().toLowerCase() + "%";
        return search(filiereId, motif);
    }
}
