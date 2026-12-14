package ma.ensa.notes.academic.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FiliereRepository extends JpaRepository<Filiere, Long> {

    boolean existsByCodeIgnoreCase(String code);

    List<Filiere> findAllByOrderByCode();
}
