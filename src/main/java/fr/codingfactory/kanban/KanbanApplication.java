package fr.codingfactory.kanban;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée. @SpringBootApplication active :
 *  - la configuration automatique (Tomcat, Jackson, validation...),
 *  - le scan des composants dans ce package et ses sous-packages
 *    (@RestController, @Service, @Configuration...).
 */
@SpringBootApplication
public class KanbanApplication {

    public static void main(String[] args) {
        // run attend la fin du menu console ; fermer ensuite arrête aussi Tomcat et H2.
        var contexte = SpringApplication.run(KanbanApplication.class, args);
        contexte.close();
    }
}
