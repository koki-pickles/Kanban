package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Commentaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Bonus US-6. */
public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {

    /** where c.tache.id = ? order by c.date asc */
    List<Commentaire> findByTacheIdOrderByDateAsc(Long tacheId);
}
