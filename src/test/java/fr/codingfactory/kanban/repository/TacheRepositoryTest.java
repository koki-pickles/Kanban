package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.ANY)
class TacheRepositoryTest {

    @Autowired
    private TacheRepository taches;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private EntityManager entityManager;

    private Utilisateur alice;
    private Tache tache1;
    private Tache tache2;
    private Tache tache3;

    @BeforeEach
    void initialiser() {

        alice = utilisateurs.save(
                new Utilisateur("Alice", "alice@test.fr"));

        tache1 = new Tache(
                "Créer la base de données",
                "Description",
                Priorite.CRITIQUE,
                null
        );

        tache1.assigner(alice);
        tache1.changerStatut(Statut.EN_COURS);
        tache1.ajouterEtiquette("backend");
        tache1.ajouterEtiquette("sql");

        tache1 = taches.save(tache1);

        tache2 = new Tache(
                "Maquetter l'accueil",
                "Description",
                Priorite.HAUTE,
                null
        );

        tache2.ajouterEtiquette("ux");
        tache2 = taches.save(tache2);

        tache3 = taches.save(new Tache(
                "Écrire le README",
                "Description",
                Priorite.BASSE,
                null
        ));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void rechercherParStatut() {

        List<Tache> resultat =
                taches.findByStatut(Statut.EN_COURS);

        assertEquals(1, resultat.size());
        assertEquals(tache1.getId(), resultat.get(0).getId());
    }

    @Test
    void rechercherParPriorite() {

        List<Tache> resultat = taches.rechercher(
                null, Priorite.HAUTE, null, null, null);

        assertEquals(1, resultat.size());
        assertEquals(tache2.getId(), resultat.get(0).getId());
    }

    @Test
    void rechercherParUtilisateur() {

        List<Tache> resultat =
                taches.findByAssigneId(alice.getId());

        assertEquals(1, resultat.size());
        assertEquals(tache1.getId(), resultat.get(0).getId());
    }

    @Test
    void rechercherParTitreIgnoreCase() {

        List<Tache> resultat =
                taches.findByTitreContainingIgnoreCase("BASE");

        assertEquals(1, resultat.size());
        assertEquals(tache1.getId(), resultat.get(0).getId());
    }

    @Test
    void rechercherParEtiquette() {

        List<Tache> resultat = taches.rechercher(
                null, null, null, null, "ux");

        assertEquals(1, resultat.size());
        assertEquals(tache2.getId(), resultat.get(0).getId());
    }

    @Test
    void rechercherAvecPlusieursCriteres() {

        List<Tache> resultat = taches.rechercher(
                Statut.EN_COURS,
                Priorite.CRITIQUE,
                alice.getId(),
                "BASE",
                "backend"
        );

        assertEquals(1, resultat.size());
        assertEquals(tache1.getId(), resultat.get(0).getId());
    }

    @Test
    void rechercherSansCritereEtSansDoublon() {

        List<Tache> resultat = taches.rechercher(
                null, null, null, null, null);

        assertEquals(3, resultat.size());

        assertTrue(resultat.stream()
                .anyMatch(t -> t.getId().equals(tache3.getId())));
    }

    @Test
    void rechercherSansResultat() {

        List<Tache> resultat = taches.rechercher(
                null, null, null, "inexistant", null);

        assertTrue(resultat.isEmpty());
    }

    @Test
    void compterParStatut() {

        assertEquals(1, taches.countByStatut(Statut.EN_COURS));
        assertEquals(2, taches.countByStatut(Statut.A_FAIRE));
        assertEquals(0, taches.countByStatut(Statut.TERMINEE));
    }
}