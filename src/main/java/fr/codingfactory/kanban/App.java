package fr.codingfactory.kanban;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.*;
import fr.codingfactory.kanban.repository.InMemoryRepository;
import fr.codingfactory.kanban.repository.Repository;
import fr.codingfactory.kanban.service.Statistiques;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class App {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM");

    public static void main(String[] args) {

        // ---------- Repositories : une seule classe générique pour les trois ----------
        Repository<Utilisateur, Long> utilisateurs = new InMemoryRepository<>();
        Repository<Tache, Long> taches = new InMemoryRepository<>();
        Repository<Projet, Long> projets = new InMemoryRepository<>();

        // ---------- Jeu de données ----------
        Utilisateur alice = utilisateurs.save(new Utilisateur(1L, "Alice", "alice@mail.com"));
        Utilisateur bob = utilisateurs.save(new Utilisateur(2L, "Bob", "bob@mail.com"));
        Utilisateur chloe = utilisateurs.save(new Utilisateur(3L, "Chloé", "chloe@mail.com"));

        // échéance en jours par rapport à aujourd'hui (négatif = passée, null = aucune)
        creer(taches, 1L, "Écrire la page de connexion", Priorite.HAUTE, 2, Statut.A_FAIRE, bob, "front");
        creer(taches, 2L, "Corriger la fuite mémoire", Priorite.CRITIQUE, -1, Statut.EN_COURS, alice, "back", "urgent");
        creer(taches, 3L, "Mettre à jour la doc", Priorite.BASSE, -5, Statut.A_FAIRE, chloe, "doc");
        creer(taches, 4L, "Revue du module paiement", Priorite.HAUTE, -2, Statut.EN_REVUE, bob, "back");
        creer(taches, 5L, "Maquette du tableau", Priorite.MOYENNE, -10, Statut.TERMINEE, chloe, "front");
        creer(taches, 6L, "Configurer la CI", Priorite.MOYENNE, 7, Statut.EN_COURS, alice, "devops");
        creer(taches, 7L, "Tests du repository", Priorite.MOYENNE, 4, Statut.EN_REVUE, chloe, "tests");
        creer(taches, 8L, "Déploiement de démo", Priorite.HAUTE, null, Statut.A_FAIRE, null, "devops");
        creer(taches, 9L, "Page de profil", Priorite.BASSE, 14, Statut.A_FAIRE, null, "front");
        creer(taches, 10L, "Sécuriser les mots de passe", Priorite.CRITIQUE, 1, Statut.EN_COURS, bob, "back", "urgent");
        creer(taches, 11L, "Modèle de données", Priorite.HAUTE, -3, Statut.TERMINEE, alice, "back");
        creer(taches, 12L, "Charte graphique", Priorite.BASSE, null, Statut.TERMINEE, chloe, "front");

        Projet projet = new Projet(1L, "KanbanBoard");
        taches.findAll().forEach(projet::ajouterTache);
        projets.save(projet);

        // ---------- 1. Le tableau, colonne par colonne ----------
        System.out.println(projet);
        for (Statut statut : Statut.values()) {
            List<Tache> colonne = taches.findAll(t -> t.getStatut() == statut);
            System.out.println("\n=== " + statut.getLibelle().toUpperCase() + " (" + colonne.size() + ") ===");
            colonne.stream().sorted().forEach(t -> System.out.println(ligne(t)));
        }

        // ---------- 2. Statistiques ----------
        Statistiques stats = new Statistiques(taches.findAll());
        System.out.println("\n=== STATISTIQUES ===");
        System.out.println("Par statut   : " + stats.nombreParStatut());
        System.out.printf("Avancement   : %.1f %%%n", stats.tauxAvancement());
        System.out.println("En retard    : " + stats.enRetard().stream()
                .map(t -> "#" + t.getId() + " " + t.getTitre())
                .collect(Collectors.joining(", ")));
        System.out.println("Charge       : " + stats.chargeParUtilisateur().entrySet().stream()
                .map(e -> e.getKey().nom() + "=" + e.getValue())
                .sorted()
                .collect(Collectors.joining(", ", "{", "}")));
        System.out.println("Top 3        : " + stats.plusPrioritaires(3));
        System.out.println("Étiquettes   : " + stats.toutesLesEtiquettes());
        System.out.println("Prochaine    : " + stats.prochaineEcheance().map(Tache::toString).orElse("aucune"));
        System.out.println("Par personne :\n" + stats.resumeParUtilisateur());

        // ---------- 3. Recherche d'une tâche inexistante ----------
        System.out.println("\n=== ERREURS MÉTIER ===");
        try {
            taches.findById(99L).orElseThrow(() -> new TacheIntrouvableException(99L));
        } catch (KanbanException e) {
            System.out.println("Erreur : " + e.getMessage());
        }

        // ---------- 4. Transitions interdites ----------
        try {
            taches.findById(5L).orElseThrow(() -> new TacheIntrouvableException(5L))
                    .changerStatut(Statut.A_FAIRE);           // TERMINEE -> A_FAIRE
        } catch (KanbanException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            taches.findById(9L).orElseThrow(() -> new TacheIntrouvableException(9L))
                    .changerStatut(Statut.TERMINEE);          // A_FAIRE -> TERMINEE
        } catch (KanbanException e) {
            System.out.println("Erreur : " + e.getMessage());
        }

        System.out.println("\n\n##### Vérifications de la partie 1 (modèle) #####\n");
        verifierModele();
    }

    /** Crée une tâche, l'amène au statut voulu, l'assigne et l'enregistre. */
    private static void creer(Repository<Tache, Long> repo, Long id, String titre, Priorite priorite,
                              Integer joursAvantEcheance, Statut statut, Utilisateur assigne,
                              String... etiquettes) {
        LocalDate echeance = joursAvantEcheance == null ? null : LocalDate.now().plusDays(joursAvantEcheance);
        Tache tache = new Tache(id, titre, "", priorite, echeance);
        if (statut != Statut.A_FAIRE) {
            tache.changerStatut(Statut.EN_COURS);   // on passe par EN_COURS (A_FAIRE -> TERMINEE est interdit)
            tache.changerStatut(statut);
        }
        tache.assigner(assigne);
        for (String etiquette : etiquettes) {
            tache.ajouterEtiquette(etiquette);
        }
        repo.save(tache);
    }

    /** Une ligne du tableau : #7 [CRITIQUE] Corriger la fuite mémoire   échéance 01/12  Alice */
    private static String ligne(Tache t) {
        String echeance = t.getEcheance() == null ? "sans échéance" : "échéance " + t.getEcheance().format(FORMAT_DATE);
        String assigne = t.getAssigne() == null ? "(personne)" : t.getAssigne().nom();
        String retard = t.estEnRetard() ? "  EN RETARD" : "";
        return String.format("#%-3d [%-8s] %-30s %-15s %s%s",
                t.getId(), t.getPriorite(), t.getTitre(), echeance, assigne, retard);
    }

    /** Vérifications de la partie 1 (modèle). */
    private static void verifierModele() {
        // ---------- 1. Enums ----------
        System.out.println("=== Enums ===");
        System.out.println(Priorite.HAUTE.getLibelle() + " - poids " + Priorite.HAUTE.getPoids()); // Haute - poids 3
        System.out.println(Statut.EN_COURS.getLibelle());                                         // En cours

        // ---------- 2. Utilisateur (record + validation) ----------
        System.out.println("\n=== Utilisateur ===");
        Utilisateur alice = new Utilisateur(1L, "Alice", "alice@mail.com");
        Utilisateur bob = new Utilisateur(2L, "Bob", "bob@mail.com");
        System.out.println(alice);                 // Utilisateur[id=1, nom=Alice, email=alice@mail.com]
        System.out.println(alice.getId());         // 1

        tester("Nom vide refusé", () -> new Utilisateur(3L, "  ", "x@mail.com"));
        tester("Email sans @ refusé", () -> new Utilisateur(3L, "Chloé", "chloe.mail.com"));

        // ---------- 3. Tache ----------
        System.out.println("\n=== Tache ===");
        LocalDate aujourdHui = LocalDate.now();
        Tache t1 = new Tache(1L, "Corriger la connexion", "Bug login", Priorite.HAUTE, aujourdHui.plusDays(3));
        Tache t2 = new Tache(2L, "Fuite mémoire", "", Priorite.CRITIQUE, aujourdHui.plusDays(10));
        Tache t3 = new Tache(3L, "Mettre à jour la doc", "", Priorite.BASSE, aujourdHui.minusDays(2)); // en retard
        Tache t4 = new Tache(4L, "Revue paiement", "", Priorite.HAUTE, null);                         // sans échéance
        Tache t5 = new Tache(5L, "Page d'accueil", "", Priorite.HAUTE, aujourdHui.plusDays(1));

        System.out.println(t1);                                 // #1 [HAUTE] Corriger la connexion (A_FAIRE)
        System.out.println("Statut initial : " + t1.getStatut()); // A_FAIRE

        t1.assigner(alice);
        t1.changerStatut(Statut.EN_COURS);
        System.out.println(t1 + " assignée à " + t1.getAssigne().nom());

        t1.ajouterEtiquette("bug");
        t1.ajouterEtiquette("bug");      // doublon ignoré
        t1.ajouterEtiquette("urgent");
        System.out.println("Étiquettes (2 attendues) : " + t1.getEtiquettes());

        tester("Titre vide refusé", () -> new Tache(9L, "", "", Priorite.BASSE, null));
        tester("Étiquettes non modifiables", () -> t1.getEtiquettes().add("hack"));

        // estEnRetard
        System.out.println("\nt3 en retard ? " + t3.estEnRetard()); // true
        System.out.println("t1 en retard ? " + t1.estEnRetard());   // false
        System.out.println("t4 en retard ? " + t4.estEnRetard());   // false (pas d'échéance)
        t3.changerStatut(Statut.EN_COURS);
        t3.changerStatut(Statut.TERMINEE);
        System.out.println("t3 terminée, en retard ? " + t3.estEnRetard()); // false

        // ---------- 4. equals / hashCode ----------
        System.out.println("\n=== equals / hashCode ===");
        Tache copieT1 = new Tache(1L, "Autre titre", "", Priorite.BASSE, null);
        System.out.println("t1.equals(copie même id) : " + t1.equals(copieT1)); // true
        Set<Tache> set = new HashSet<>();
        set.add(t1);
        t1.changerStatut(Statut.EN_REVUE);   // on modifie après ajout
        System.out.println("Toujours trouvée dans le HashSet : " + set.contains(t1)); // true

        // ---------- 5. compareTo ----------
        System.out.println("\n=== Tri (compareTo) ===");
        List<Tache> liste = new ArrayList<>(List.of(t1, t2, t3, t4, t5));
        Collections.sort(liste);
        liste.forEach(t -> System.out.println(t + "  échéance " + t.getEcheance()));
        // Attendu : t2 (CRITIQUE), puis les HAUTE : t5 (J+1), t1 (J+3), t4 (null), puis t3 (BASSE)

        // ---------- 6. Projet ----------
        System.out.println("\n=== Projet ===");
        Projet projet = new Projet(1L, "KanbanBoard");
        projet.ajouterTache(t1);
        projet.ajouterTache(t2);
        System.out.println(projet);                                  // 2 tâches
        tester("Doublon refusé", () -> projet.ajouterTache(copieT1)); // même id que t1
        tester("getTaches non modifiable", () -> projet.getTaches().add(t3));
        System.out.println("Retrait #2 : " + projet.retirerTache(2L));   // true
        System.out.println("Retrait #99 : " + projet.retirerTache(99L)); // false
        System.out.println(projet);                                  // 1 tâche
    }

    /** Vérifie qu'une action lève bien une exception. */
    private static void tester(String nom, Runnable action) {
        try {
            action.run();
            System.out.println("ÉCHEC  " + nom + " : aucune exception levée");
        } catch (RuntimeException e) {
            System.out.println("OK     " + nom + " -> " + e.getClass().getSimpleName()
                    + (e.getMessage() != null ? " : " + e.getMessage() : ""));
        }
    }
}