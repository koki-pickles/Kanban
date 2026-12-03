package fr.codingfactory.kanban;

import fr.codingfactory.kanban.config.DemoKanban;
import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.LimiteWipException;
import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.*;
import fr.codingfactory.kanban.repository.*;
import fr.codingfactory.kanban.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = KanbanServicesTest.ConfigurationTest.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:kanban-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.h2.console.enabled=false",
        "kanban.wip.limite-par-personne=3", "logging.level.root=ERROR", "debug=false"
})
class KanbanServicesTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @EntityScan(basePackageClasses = Tache.class)
    @EnableJpaRepositories(basePackageClasses = TacheRepository.class)
    @Import({TacheService.class, UtilisateurService.class, ProjetService.class})
    static class ConfigurationTest {}

    @Autowired TacheService taches;
    @Autowired UtilisateurService utilisateurs;
    @Autowired ProjetService projets;
    @Autowired TacheRepository tacheRepository;
    @Autowired UtilisateurRepository utilisateurRepository;
    @Autowired ProjetRepository projetRepository;
    @Autowired ChangementStatutRepository historiqueRepository;

    @BeforeEach
    void viderLaBase() {
        projetRepository.deleteAll();
        tacheRepository.deleteAll();
        utilisateurRepository.deleteAll();
    }

    private DemoKanban demo() {
        return new DemoKanban(taches, utilisateurs, projets);
    }

    private Map<Long, Statut> statuts() {
        return taches.lister().stream().collect(Collectors.toMap(Tache::getId, Tache::getStatut));
    }

    @Test
    void initialiseUneSeuleFoisPuisConserveLesDonnees() {
        assertDoesNotThrow(() -> demo().run());
        assertEquals(3, taches.compter());
        assertEquals(2, utilisateurs.compter());
        assertEquals(1, projets.compter());
        assertEquals(2, taches.compterCommentaires());

        Map<Long, Statut> avant = statuts();
        long historiqueAvant = historiqueRepository.count();
        assertDoesNotThrow(() -> demo().run());
        assertEquals(avant, statuts());
        assertEquals(historiqueAvant, historiqueRepository.count());
        assertEquals(2, utilisateurs.compter());
        assertEquals(2, taches.compterCommentaires());
    }

    @Test
    void accepteUnTableauVideAvecDesUtilisateursExistants() {
        utilisateurs.creer("Camille", "camille@example.fr");
        assertDoesNotThrow(() -> demo().run());
        assertEquals(0, taches.compter());
        assertEquals(1, utilisateurs.compter());
    }

    @Test
    void accepteDesTachesSansUtilisateurEtSansDonneesDeDemo() {
        Tache existante = taches.creer("Travail existant", null, Priorite.BASSE, null);
        assertDoesNotThrow(() -> demo().run());
        assertEquals(Map.of(existante.getId(), Statut.A_FAIRE), statuts());
        assertEquals(0, utilisateurs.compter());
    }

    @Test
    void preserveLeTravailExistantAvecWipPleinEtHomonymes() {
        Utilisateur alice = utilisateurs.creer("Alice", "alice@kanban.fr");
        Utilisateur autreAlice = utilisateurs.creer("Alice", "alice.autre@example.fr");
        for (int i = 0; i < 3; i++) {
            Tache tache = taches.creer("Travail Alice " + i, null, Priorite.BASSE, null);
            taches.assigner(tache.getId(), alice.getId());
            taches.changerStatut(tache.getId(), Statut.EN_COURS);
        }
        Tache autre = taches.creer("Autre personne", null, Priorite.HAUTE, null);
        taches.assigner(autre.getId(), autreAlice.getId());
        Map<Long, Statut> avant = statuts();
        long historiqueAvant = historiqueRepository.count();

        assertDoesNotThrow(() -> demo().run());

        assertEquals(avant, statuts());
        assertEquals(historiqueAvant, historiqueRepository.count());
        assertEquals(2, utilisateurs.compter());
        assertEquals(Map.of(alice.getId(), 3L, autreAlice.getId(), 1L),
                taches.chargeParUtilisateur().stream().collect(Collectors.toMap(
                        ChargeUtilisateur::utilisateurId, ChargeUtilisateur::nombreDeTaches)));
        String resume = taches.statistiques().resumeParUtilisateur();
        assertEquals(2, resume.lines().count());
        assertTrue(resume.contains("(#" + alice.getId() + ")"));
        assertTrue(resume.contains("(#" + autreAlice.getId() + ")"));
    }

    @Test
    void normaliseLEmailAvantDeVerifierSonUnicite() {
        utilisateurs.creer("Alice", "alice@example.fr");
        assertThrows(EmailDejaUtiliseException.class,
                () -> utilisateurs.creer("Alice bis", " ALICE@EXAMPLE.FR "));
        assertEquals(1, utilisateurs.compter());
    }

    @Test
    void uneModificationInvalideNeChangePasLaBase() {
        Tache tache = taches.creer("Titre initial", "Description initiale", Priorite.BASSE, null);
        assertThrows(IllegalArgumentException.class,
                () -> taches.modifier(tache.getId(), "Nouveau titre", "d".repeat(1001), Priorite.HAUTE, null));
        Tache conservee = taches.trouver(tache.getId());
        assertEquals("Titre initial", conservee.getTitre());
        assertEquals("Description initiale", conservee.getDescription());
    }

    @Test
    void respecteLeWipSansModifierLesDonneesLorsDUnRefus() {
        Utilisateur alice = utilisateurs.creer("Alice", "alice@example.fr");
        Long premiere = null;
        for (int i = 0; i < 3; i++) {
            Tache tache = taches.creer("En cours " + i, null, Priorite.MOYENNE, null);
            taches.assigner(tache.getId(), alice.getId());
            taches.changerStatut(tache.getId(), Statut.EN_COURS);
            premiere = tache.getId();
        }
        Tache supplementaire = taches.creer("Supplémentaire", null, Priorite.MOYENNE, null);
        taches.assigner(supplementaire.getId(), alice.getId());
        assertThrows(LimiteWipException.class,
                () -> taches.changerStatut(supplementaire.getId(), Statut.EN_COURS));
        assertEquals(Statut.A_FAIRE, taches.trouver(supplementaire.getId()).getStatut());
        assertTrue(taches.historique(supplementaire.getId()).isEmpty());

        Tache nonAssignee = taches.creer("Non assignée", null, Priorite.MOYENNE, null);
        taches.changerStatut(nonAssignee.getId(), Statut.EN_COURS);
        assertThrows(LimiteWipException.class, () -> taches.assigner(nonAssignee.getId(), alice.getId()));
        assertNull(taches.trouver(nonAssignee.getId()).getAssigne());

        taches.changerStatut(premiere, Statut.EN_REVUE);
        assertDoesNotThrow(() -> taches.changerStatut(supplementaire.getId(), Statut.EN_COURS));
        assertEquals(3, taches.compterEnCoursPour(alice.getId()));
    }

    @Test
    void supprimeEnCascadeLesCommentairesEtLHistoriqueDuProjet() {
        Utilisateur auteur = utilisateurs.creer("Camille", "camille@example.fr");
        Projet projet = projets.creer("Projet");
        Tache tache = taches.creer("À supprimer", null, Priorite.MOYENNE, null);
        projets.ajouterTache(projet.getId(), tache.getId());
        taches.commenter(tache.getId(), auteur.getId(), "Commentaire");
        taches.changerStatut(tache.getId(), Statut.EN_COURS);
        projets.supprimer(projet.getId());
        assertEquals(0, taches.compter());
        assertEquals(0, taches.compterCommentaires());
        assertEquals(0, historiqueRepository.count());
        assertThrows(TacheIntrouvableException.class, () -> taches.commentaires(tache.getId()));
    }

    @Test
    void rechercheEtPagineAvecUnOrdreStableEnCasDEgalite() {
        Utilisateur alice = utilisateurs.creer("Alice", "alice@example.fr");
        Tache alpha = taches.creer("Alpha", null, Priorite.HAUTE, LocalDate.now(), "ux");
        Tache autreAlpha = taches.creer("Alpha", null, Priorite.HAUTE, LocalDate.now(), "ux");
        Tache zulu = taches.creer("Zulu", null, Priorite.BASSE, null);
        taches.assigner(alpha.getId(), alice.getId());

        assertEquals(List.of(alpha.getId()), taches.rechercher(Statut.A_FAIRE, Priorite.HAUTE,
                alice.getId(), "ALP", " UX ").stream().map(Tache::getId).toList());
        assertEquals(alpha.getId(), taches.listerPage(0, 1, "titre", true).getContent().get(0).getId());
        assertEquals(autreAlpha.getId(), taches.listerPage(1, 1, "titre", true).getContent().get(0).getId());
        assertEquals(zulu.getId(), taches.listerPage(0, 1, "titre", false).getContent().get(0).getId());
        assertTrue(taches.listerPage(99, 2, "id", true).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> taches.listerPage(-1, 2, "id", true));
        assertThrows(IllegalArgumentException.class, () -> taches.listerPage(0, 0, "id", true));
        assertThrows(IllegalArgumentException.class, () -> taches.listerPage(0, 2, "inconnu", true));
    }
}
