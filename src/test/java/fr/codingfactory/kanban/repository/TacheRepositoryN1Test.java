package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Bonus : prouve que le N + 1 a disparu en comptant les requêtes SQL.
 * Sans @EntityGraph : 16 requêtes pour 10 tâches. Avec : 1.
 */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class TacheRepositoryN1Test {

    @Autowired
    TestEntityManager em;

    @Autowired
    TacheRepository taches;

    @Autowired
    EntityManagerFactory emf;

    Statistics stats;

    @BeforeEach
    void creerLesDonnees() {
        // ARRANGE : 3 utilisateurs, 2 projets, 10 tâches avec 2 étiquettes chacune
        Utilisateur[] personnes = {
                em.persist(new Utilisateur("Alice", "alice@test.fr")),
                em.persist(new Utilisateur("Bob", "bob@test.fr")),
                em.persist(new Utilisateur("Chloe", "chloe@test.fr"))
        };
        Projet[] projets = {
                em.persist(new Projet("Site web")),
                em.persist(new Projet("Application"))
        };
        for (int i = 0; i < 10; i++) {
            Tache t = new Tache("Tache " + i, null, Priorite.MOYENNE, null);
            t.assigner(personnes[i % 3]);
            t.setProjet(projets[i % 2]);
            t.ajouterEtiquette("etiquette" + i);
            t.ajouterEtiquette("commune");
            em.persist(t);
        }
        em.flush();   // envoie les INSERT
        em.clear();   // vide le cache : la suite doit vraiment lire la base

        stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();   // on ne compte que les requêtes du test
    }

    /** Lit toutes les relations, comme le ferait l'affichage ou Statistiques. */
    private void lireLesRelations(List<Tache> liste) {
        for (Tache t : liste) {
            t.getEtiquettes().size();
            if (t.getAssigne() != null) {
                t.getAssigne().getNom();
            }
            if (t.getProjet() != null) {
                t.getProjet().getNom();
            }
        }
    }

    @Test
    void findAllCharge10TachesEnUneSeuleRequete() {
        List<Tache> liste = taches.findAll();
        lireLesRelations(liste);

        assertEquals(10, liste.size());
        assertEquals(1, stats.getPrepareStatementCount());
    }

    @Test
    void rechercherChargeToutEnUneSeuleRequete() {
        List<Tache> liste = taches.rechercher(null, null, null, null, null);
        lireLesRelations(liste);

        assertEquals(10, liste.size());
        assertEquals(1, stats.getPrepareStatementCount());
    }

    @Test
    void unePageCouteDeuxRequetes() {
        Page<Tache> page = taches.findAll(PageRequest.of(0, 4, Sort.by("id")));
        lireLesRelations(page.getContent());

        assertEquals(4, page.getContent().size());
        assertEquals(10, page.getTotalElements());
        // 1 requête pour la page + 1 requête count pour le total
        assertEquals(2, stats.getPrepareStatementCount());
    }
}
