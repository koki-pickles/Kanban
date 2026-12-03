package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Projet;
import org.springframework.data.jpa.repository.JpaRepository;

/** Bonus US-5. */
public interface ProjetRepository extends JpaRepository<Projet, Long> {
}
