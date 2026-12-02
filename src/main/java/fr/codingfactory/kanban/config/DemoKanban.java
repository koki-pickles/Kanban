package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.Statistiques;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage.
 * C'est le "main" de notre application console.
 */
@Component
public class DemoKanban implements CommandLineRunner {

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;

    public DemoKanban(TacheService tacheService, UtilisateurService utilisateurService) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
    }

    @Override
    public void run(String... args) {
        System.out.println();
        System.out.println("=== Au démarrage : " + tacheService.compter() + " tâche(s) enregistrée(s) ===");

        if (utilisateurService.compter() == 0) {
            creerDonneesDeDemo();
        }

        System.out.println("\n--- Toutes les tâches ---");
        tacheService.lister().forEach(System.out::println);

        System.out.println("\n--- Tâches EN_COURS ---");
        tacheService.parStatut(Statut.EN_COURS).forEach(System.out::println);

        System.out.println("\n--- Une transition interdite ---");
        Tache derniere = tacheService.lister().get(tacheService.lister().size() - 1);
        try {
            tacheService.changerStatut(derniere.getId(), Statut.TERMINEE);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        System.out.println("\n--- Statistiques ---");
        Statistiques stats = tacheService.statistiques();
        System.out.println("Par statut      : " + stats.nombreParStatutComplet());
        System.out.println("Avancement      : " + Math.round(stats.tauxAvancement()) + " %");
        System.out.println(stats.resumeParUtilisateur());
        System.out.println();
    }

    private void creerDonneesDeDemo() {
        System.out.println("Base vide : création des données de démonstration");
        Utilisateur alice = utilisateurService.creer("Alice", "alice@kanban.fr");
        Utilisateur bob = utilisateurService.creer("Bob", "bob@kanban.fr");

        LocalDate j = LocalDate.now();
        Tache t1 = tacheService.creer("Maquetter l'écran d'accueil", "Figma",
                Priorite.HAUTE, j.plusDays(2), "ux");
        Tache t2 = tacheService.creer("Créer la base de données", null,
                Priorite.CRITIQUE, j.plusDays(1), "back", "jpa");
        tacheService.creer("Écrire le README", null, Priorite.BASSE, null, "doc");

        tacheService.assigner(t1.getId(), alice.getId());
        tacheService.assigner(t2.getId(), bob.getId());
        tacheService.changerStatut(t2.getId(), Statut.EN_COURS);
    }
}
