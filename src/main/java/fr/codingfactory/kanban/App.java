package fr.codingfactory.kanban;

import fr.codingfactory.kanban.model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class App {

    public static void main(String[] args) {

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