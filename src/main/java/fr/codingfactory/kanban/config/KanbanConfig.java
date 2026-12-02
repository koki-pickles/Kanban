package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.InMemoryRepository;
import fr.codingfactory.kanban.repository.Repository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Nos repositories du jour 1 ne portent aucune annotation Spring.
 * On les déclare ici comme "beans" : Spring crée UNE instance de chaque
 * et l'injecte partout où on la demande (injection par constructeur).
 *
 * Avec JPA, ces deux méthodes disparaîtront : Spring Data JPA
 * fournira lui-même les repositories.
 */
@Configuration
public class KanbanConfig {

    @Bean
    public Repository<Tache, Long> tacheRepository() {
        return new InMemoryRepository<>();
    }

    @Bean
    public Repository<Utilisateur, Long> utilisateurRepository() {
        return new InMemoryRepository<>();
    }
}
