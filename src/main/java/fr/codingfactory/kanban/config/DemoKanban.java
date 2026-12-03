package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.exception.LimiteWipException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage.
 * C'est le "main" de notre application console.
 */
@Component
@Order(1)
public class DemoKanban implements CommandLineRunner {

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final ProjetService projetService;

    public DemoKanban(TacheService tacheService, UtilisateurService utilisateurService,
                      ProjetService projetService) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.projetService = projetService;
    }

    @Override
    public void run(String... args) {
        System.out.println();
        System.out.println("=== Au démarrage : " + tacheService.compter() + " tâche(s) enregistrée(s) ===");

        // Les données survivent aux redémarrages : on ne crée la démo que sur une base vide
        if (utilisateurService.compter() == 0) {
            creerDonneesDeDemo();
        } else {
            testDePersistance();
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

        demoGestionTaches();
        demoRecherche();
        demoUtilisateurs();
        demoProjetsEtCommentaires();
        demoLimiteWip();

        System.out.println("\n--- Statistiques ---");
        Statistiques stats = tacheService.statistiques();
        System.out.println("Par statut      : " + stats.nombreParStatutComplet());
        System.out.println("Avancement      : " + Math.round(stats.tauxAvancement()) + " %");
        System.out.println(stats.resumeParUtilisateur());
        demoStatistiquesJpql();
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

        // Bonus US-5 et US-6
        Projet site = projetService.creer("Site vitrine");
        projetService.ajouterTache(site.getId(), t1.getId());
        projetService.ajouterTache(site.getId(), t2.getId());
        tacheService.commenter(t2.getId(), bob.getId(), "Schéma validé, je crée les tables.");
        tacheService.commenter(t2.getId(), alice.getId(), "Pense à l'index sur l'email.");
    }

    /**
     * Partie 5 : au 2e lancement, la maquette passe EN_COURS.
     * Au 3e lancement, elle doit toujours être EN_COURS : le changement a été sauvegardé.
     */
    private void testDePersistance() {
        System.out.println("\n--- Test de persistance ---");
        tacheService.parMotDuTitre("maquetter").stream()
                .filter(t -> t.getStatut() == Statut.A_FAIRE)
                .forEach(t -> {
                    tacheService.changerStatut(t.getId(), Statut.EN_COURS);
                    System.out.println("#" + t.getId() + " passe EN_COURS : relancez pour vérifier qu'il le reste");
                });
    }

    private void demoGestionTaches() {

        System.out.println("\n=== US-2 : Gestion des tâches ===");

        // 1. Créer une tâche
        Tache t = tacheService.creer(
                "Tâche de test US-2",
                "Description initiale",
                Priorite.MOYENNE,
                LocalDate.now().plusDays(3)
        );

        Long id = t.getId();
        System.out.println("Création : " + tacheService.trouver(id));

        // 2. Modifier la tâche
        tacheService.modifier(
                id,
                "Tâche modifiée",
                "Nouvelle description",
                Priorite.HAUTE,
                LocalDate.now().plusDays(5)
        );

        System.out.println("Modification : " + tacheService.trouver(id));

        // 3. Tester une transition interdite
        try {
            tacheService.changerStatut(id, Statut.TERMINEE);
            System.out.println("ECHEC : transition acceptée");
        } catch (KanbanException e) {
            System.out.println("Refus attendu : " + e.getMessage());
        }

        // 4. Faire avancer la tâche
        tacheService.changerStatut(id, Statut.EN_COURS);
        System.out.println("Nouveau statut : "
                + tacheService.trouver(id).getStatut());

        // 5. Assigner la tâche
        Utilisateur utilisateur = utilisateurService.lister().get(0);
        tacheService.assigner(id, utilisateur.getId());

        System.out.println("Assignée à : "
                + tacheService.trouver(id).getAssigne().getNom());

        // 6. Tester un utilisateur inconnu
        try {
            tacheService.assigner(id, Long.MAX_VALUE);
            System.out.println("ECHEC : utilisateur accepté");
        } catch (KanbanException e) {
            System.out.println("Refus attendu : " + e.getMessage());
        }

        System.out.println("\n=== US-8 : Historique des statuts ===");

        tacheService.changerStatut(id, Statut.EN_REVUE);
        tacheService.changerStatut(id, Statut.TERMINEE);

        // Vérifier qu'un statut inchangé ne crée pas de doublon
        tacheService.changerStatut(id, Statut.TERMINEE);

        tacheService.historique(id)
                .forEach(System.out::println);

        // 7. Supprimer la tâche
        tacheService.supprimer(id);

        // 8. Vérifier la suppression
        try {
            tacheService.trouver(id);
            System.out.println("ECHEC : tâche encore présente");
        } catch (KanbanException e) {
            System.out.println("Suppression vérifiée : " + e.getMessage());
        }
    }

    /** Partie 4 : US-4, la recherche. */
    private void demoRecherche() {
        System.out.println("\n--- Recherche : priorité CRITIQUE et mot « base » ---");
        tacheService.rechercher(null, Priorite.CRITIQUE, null, "base", null)
                .forEach(System.out::println);

        System.out.println("\n--- Recherche : étiquette « ux » ---");
        tacheService.rechercher(null, null, null, "", "UX")
                .forEach(System.out::println);

        System.out.println("\n--- Recherche sans aucun critère (toutes les tâches) ---");
        tacheService.rechercher(null, null, null, null, null)
                .forEach(System.out::println);

        System.out.println("\n--- Tâches d'Alice (utilisateur 1) ---");
        tacheService.assigneesA(1L).forEach(System.out::println);

        System.out.println("\nTâches EN_COURS (countByStatut) : "
                + tacheService.compterParStatut(Statut.EN_COURS));
    }

    /** US-3 : lister les utilisateurs, refuser un email déjà pris. */
    private void demoUtilisateurs() {
        System.out.println("\n--- Utilisateurs ---");
        utilisateurService.lister().forEach(System.out::println);

        System.out.println("\n--- Création avec un email déjà pris ---");
        try {
            utilisateurService.creer("Alice bis", "ALICE@kanban.fr");
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
    }

    /** Bonus : projets (US-5) et commentaires (US-6). */
    private void demoProjetsEtCommentaires() {
        System.out.println("\n--- Bonus : projets ---");
        projetService.lister().forEach(p -> {
            System.out.println(p);
            projetService.taches(p.getId()).forEach(t -> System.out.println("   " + t));
        });

        System.out.println("\n--- Bonus : commentaires de « Créer la base de données » ---");
        tacheService.parMotDuTitre("base de données").forEach(t ->
                tacheService.commentaires(t.getId()).forEach(c -> System.out.println("   " + c)));

        System.out.println("\n--- Bonus : suppression en cascade ---");
        Projet temporaire = projetService.creer("Projet temporaire");
        Tache jetable = tacheService.creer("Tâche jetable", null, Priorite.BASSE, null);
        projetService.ajouterTache(temporaire.getId(), jetable.getId());
        tacheService.commenter(jetable.getId(), 1L, "Ce commentaire va disparaître");
        System.out.println("Avant : " + tacheService.compter() + " tâches, "
                + tacheService.compterCommentaires() + " commentaires");
        projetService.supprimer(temporaire.getId());     // projet -> tâches -> commentaires
        System.out.println("Après suppression du projet : " + tacheService.compter() + " tâches, "
                + tacheService.compterCommentaires() + " commentaires");
    }

    // us 9 - stats coming from Query
    private void demoStatistiquesJpql(){
        System.out.println("\n--- Statistiques calculées par JPQL ---");

        Tache retard = tacheService.creer(
                "Tâche en retard US-9",
                null,
                Priorite.MOYENNE,
                LocalDate.now().minusDays(2));
        Statistiques streams = tacheService.statistiques();

        System.out.println("Charge par personne :");
        List<ChargeUtilisateur> charges = tacheService.chargeParUtilisateur();
        charges.forEach(c -> System.out.println("   " + c.nom() + " : " + c.nombreDeTaches()));

        System.out.println("En retard :");
        List<Tache> enRetard = tacheService.enRetard();
        enRetard.forEach(t -> System.out.println("   " + t + " échéance " + t.getEcheance()));

        Map<String, Long> chargeJpql = charges.stream()
                .collect(Collectors.toMap(ChargeUtilisateur::nom, ChargeUtilisateur::nombreDeTaches));
        Map<String, Long> chargeStreams = streams.chargeParUtilisateur().entrySet().stream()
                .collect(Collectors.toMap(e -> e.getKey().getNom(), Map.Entry::getValue));
        System.out.println("Charge identique aux streams    : " + chargeJpql.equals(chargeStreams));
        System.out.println("Retards identiques aux streams  : "
                + enRetard.stream().map(Tache::getId).toList()
                .equals(streams.enRetard().stream().map(Tache::getId).toList()));

        tacheService.supprimer(retard.getId());

    }

    private void demoLimiteWip() {

    System.out.println("\n=== US-10 : Limite WIP ===");

    Utilisateur alice = utilisateurService.lister()
            .stream()
            .filter(u -> u.getEmail().equalsIgnoreCase(
                    "alice@kanban.fr"))
            .findFirst()
            .orElseThrow();

    Long aliceId = alice.getId();

    List<Long> tachesDeTest = new ArrayList<>();
    List<Long> tachesEnCours = new ArrayList<>();

    try {

        // 1. Remplir la capacité disponible d'Alice

        long nombreActuel =
                tacheService.compterEnCoursPour(aliceId);

        int limite = tacheService.getLimiteWip();

        System.out.println("Limite WIP : " + limite);

        for (long i = nombreActuel; i < limite; i++) {

            Tache t = tacheService.creer(
                    "Tâche temporaire US-10",
                    null,
                    Priorite.MOYENNE,
                    null
            );

            tachesDeTest.add(t.getId());

            tacheService.assigner(t.getId(), aliceId);

            tacheService.changerStatut(
                    t.getId(), Statut.EN_COURS);

            tachesEnCours.add(t.getId());
        }

        System.out.println("Tâches en cours d'Alice : "
                + tacheService.compterEnCoursPour(aliceId));

        // 2. Créer une tâche supplémentaire

        Tache supplementaire = tacheService.creer(
                "Tâche supplémentaire US-10",
                null,
                Priorite.HAUTE,
                null
        );

        tachesDeTest.add(supplementaire.getId());

        tacheService.assigner(
                supplementaire.getId(), aliceId);

        // 3. Tester le refus du changement de statut

        try {

            tacheService.changerStatut(
                    supplementaire.getId(), Statut.EN_COURS);

            System.out.println("ECHEC : limite non respectée");
            return;

        } catch (LimiteWipException e) {

            System.out.println(
                    "Changement refusé : " + e.getMessage());
        }

        // 4. Tester le refus d'une assignation

        Tache nonAssignee = tacheService.creer(
                "Tâche non assignée US-10",
                null,
                Priorite.MOYENNE,
                null
        );

        tachesDeTest.add(nonAssignee.getId());

        tacheService.changerStatut(
                nonAssignee.getId(), Statut.EN_COURS);

        try {

            tacheService.assigner(
                    nonAssignee.getId(), aliceId);

            System.out.println(
                    "ECHEC : assignation acceptée");
            return;

        } catch (LimiteWipException e) {

            System.out.println(
                    "Assignation refusée : " + e.getMessage());
        }

        // 5. Libérer une place et réessayer

        if (!tachesEnCours.isEmpty()) {

            tacheService.changerStatut(
                    tachesEnCours.get(0),
                    Statut.EN_REVUE);

            System.out.println(
                    "Une place vient de se libérer.");

            tacheService.changerStatut(
                    supplementaire.getId(), Statut.EN_COURS);

            System.out.println(
                    "Changement accepté : "
                    + tacheService.trouver(
                            supplementaire.getId()));

            System.out.println("Tâches en cours d'Alice : "
                    + tacheService.compterEnCoursPour(aliceId));

        } else {

            System.out.println(
                    "Alice était déjà à sa limite : "
                    + "test de libération ignoré.");
        }

    } finally {

        // Nettoyer les tâches temporaires de la démo
        for (Long id : tachesDeTest) {
            tacheService.supprimer(id);
        }
    }
}
}
