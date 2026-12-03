package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /** select count(*) > 0 ... where upper(email) = upper(?) */
    boolean existsByEmailIgnoreCase(String email);
}
