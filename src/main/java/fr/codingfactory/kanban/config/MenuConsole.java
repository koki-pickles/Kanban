package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.service.TacheService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

@Component
@Order(2)                       // après DemoKanban
public class MenuConsole implements CommandLineRunner {

    // Codes couleur ANSI (console IntelliJ et terminaux Linux)
    private static final String RESET = "\u001B[0m";
    private static final String ROUGE = "\u001B[31m";
    private static final String VERT = "\u001B[32m";
    private static final String CYAN = "\u001B[36m";

    private final TacheService tacheService;
    private final Scanner scanner = new Scanner(System.in);

    public MenuConsole(TacheService tacheService) { this.tacheService = tacheService; }

    @Override
    public void run(String... args) {
        boolean continuer = true;
        while (continuer) {
            afficherMenu();
            try {
                switch (lireEntier("Choix : ")) {
                    case 1 -> lister();
                    case 2 -> creer();
                    case 3 -> faireAvancer();
                    case 4 -> rechercher();
                    case 5 -> listerAvecPagination();
                    case 6 -> assigner();
                    case 0 -> continuer = false;
                    default -> System.out.println("Choix inconnu");
                }
            } catch (KanbanException | IllegalArgumentException | DateTimeParseException e) {
                System.out.println(ROUGE + "Erreur : " + e.getMessage() + RESET);
            } catch (NoSuchElementException e) {
                System.out.println("Fin de la saisie : fermeture du Kanban.");
                continuer = false;
            }
        }
    }

    private int lireEntier(String question) {
        System.out.println(question);
        return Integer.parseInt(scanner.nextLine().trim());
    }


    private String lireTexte(String question) {
        System.out.println(question);
        String s = scanner.nextLine().trim();
        return s.isEmpty() ? null : s;
    }

    /** Saisie vide = null ; valeur inconnue = IllegalArgumentException (attrapée dans run). */
    private <E extends Enum<E>> E lireEnum(String question, Class<E> type) {
        String s = lireTexte(question + " " + Arrays.toString(type.getEnumConstants()) + " :");
        return s == null ? null : Enum.valueOf(type, s.toUpperCase(Locale.ROOT));
    }

    private void afficherMenu() {
        System.out.println(CYAN + """

                ╔════════════════════╗
                ║       KANBAN       ║
                ╠════════════════════╣
                ║  1. Lister         ║
                ║  2. Créer          ║
                ║  3. Faire avancer  ║
                ║  4. Rechercher     ║
                ║  5. Tri/Pagination ║
                ║  6. Assigner       ║
                ║  0. Quitter        ║
                ╚════════════════════╝""" + RESET);
    }

    private void lister() {
        List<Tache> taches = tacheService.lister();
        if (taches.isEmpty()) {
            System.out.println("Aucune tâche");
        }
        taches.forEach(System.out::println);
    }

    /** Titre et priorité obligatoires : c'est Tache qui le vérifie, pas le menu. */
    private void creer() {
        String titre = lireTexte("Titre :");
        String description = lireTexte("Description (vide = aucune) :");
        Priorite priorite = lireEnum("Priorité", Priorite.class);
        String echeance = lireTexte("Échéance AAAA-MM-JJ (vide = aucune) :");
        String etiquettes = lireTexte("Étiquettes séparées par des virgules (vide = aucune) :");

        Tache t = tacheService.creer(titre, description, priorite,
                echeance == null ? null : LocalDate.parse(echeance),
                etiquettes == null ? new String[0] : etiquettes.split("\\s*,\\s*"));
        System.out.println(VERT + "Créée : " + t + RESET);
    }

    private void faireAvancer() {
        long id = Long.parseLong(lireTexte("Id de la tâche :"));
        Statut statut = lireEnum("Nouveau statut", Statut.class);
        System.out.println(VERT + "Modifiée : " + tacheService.changerStatut(id, statut) + RESET);
    }

    /** Utilisateur inconnu ou limite WIP : c'est TacheService qui refuse, pas le menu. */
    private void assigner() {
        long id = Long.parseLong(lireTexte("Id de la tâche :"));
        long utilisateurId = Long.parseLong(lireTexte("Id de l'utilisateur :"));
        Tache t = tacheService.assigner(id, utilisateurId);
        System.out.println(VERT + "Assignée à " + t.getAssigne().getNom() + " : " + t + RESET);
    }

    private void rechercher() {
        System.out.println("(laisser vide pour ignorer un critère)");
        Statut statut = lireEnum("Statut", Statut.class);
        Priorite priorite = lireEnum("Priorité", Priorite.class);
        String assigne = lireTexte("Id de l'utilisateur assigné :");
        String mot = lireTexte("Mot du titre :");
        String etiquette = lireTexte("Étiquette :");

        List<Tache> resultats = tacheService.rechercher(statut, priorite,
                assigne == null ? null : Long.parseLong(assigne), mot, etiquette);
        if (resultats.isEmpty()) {
            System.out.println("Aucun résultat");
        }
        resultats.forEach(System.out::println);
    }

    private void listerAvecPagination() {
        String champ = lireTexte("Trier par (id, titre, echeance) :");
        int ordre = lireEntier("1. Croissant / 2. Décroissant :");
        if (ordre != 1 && ordre != 2) {
            throw new IllegalArgumentException("Ordre de tri invalide");
        }

        int numero = lireEntier("Numéro de page (à partir de 1) :");
        if (numero < 1) {
            throw new IllegalArgumentException("Le numéro de page doit être supérieur ou égal à 1");
        }
        int taille = lireEntier("Nombre de tâches par page :");

        Page<Tache> page = tacheService.listerPage(numero - 1, taille, champ, ordre == 1);
        if (page.isEmpty()) {
            System.out.println("Aucune tâche sur cette page");
            return;
        }

        page.getContent().forEach(System.out::println);

        System.out.println("Page " + (page.getNumber() + 1) + " / " + page.getTotalPages());
        System.out.println("Total : " + page.getTotalElements() + " tâche(s)");
    }
}
