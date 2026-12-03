package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.ChangementStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChangementStatutRepository
        extends JpaRepository<ChangementStatut, Long> {

    List<ChangementStatut> findByTacheIdOrderByDateAscIdAsc(
            Long tacheId);
}