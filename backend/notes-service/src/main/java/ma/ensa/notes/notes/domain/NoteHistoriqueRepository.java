package ma.ensa.notes.notes.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteHistoriqueRepository extends JpaRepository<NoteHistorique, Long> {

    List<NoteHistorique> findByNoteIdOrderByDateModificationDesc(Long noteId);

    void deleteByNoteId(Long noteId);
}
