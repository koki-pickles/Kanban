package fr.codingfactory.kanban.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class ValidationModeleTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"@", "alice@", "a@@b", "alice", "a b@example.fr",
            ".alice@example.fr", "alice..bob@example.fr", "alice@-example.fr", "alice@example..fr"})
    void refuseLesEmailsInvalides(String email) {
        assertThrows(IllegalArgumentException.class, () -> new Utilisateur("Alice", email));
    }

    @ParameterizedTest
    @ValueSource(strings = {"alice@example.fr", " ALICE@EXAMPLE.FR ",
            "alice.bob+kanban@sous-domaine.example.fr", "o'brien@example.fr"})
    void accepteEtNormaliseLesEmailsValides(String email) {
        Utilisateur utilisateur = new Utilisateur("Alice", email);
        assertEquals(email.trim().toLowerCase(Locale.ROOT), utilisateur.getEmail());
    }

    @Test
    void refuseLesValeursQuiDepasseraientLesColonnesSql() {
        assertThrows(IllegalArgumentException.class,
                () -> new Tache("t".repeat(101), null, Priorite.MOYENNE, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Tache("Titre", "d".repeat(1001), Priorite.MOYENNE, null));

        Tache tache = new Tache("Titre", null, Priorite.MOYENNE, null);
        assertThrows(IllegalArgumentException.class, () -> tache.setTitre("t".repeat(101)));
        assertThrows(IllegalArgumentException.class, () -> tache.setDescription("d".repeat(1001)));
        assertThrows(IllegalArgumentException.class, () -> tache.ajouterEtiquette("e".repeat(256)));
        assertEquals("Titre", tache.getTitre());
        assertNull(tache.getDescription());

        Utilisateur auteur = new Utilisateur("Alice", "alice@example.fr");
        assertThrows(IllegalArgumentException.class,
                () -> new Utilisateur("n".repeat(256), "alice@example.fr"));
        assertThrows(IllegalArgumentException.class,
                () -> new Commentaire(tache, auteur, "c".repeat(1001)));
        assertThrows(IllegalArgumentException.class, () -> new Projet("p".repeat(256)));
    }

    @Test
    void accepteLesLongueursLimites() {
        Tache tache = new Tache("t".repeat(100), "d".repeat(1000), Priorite.MOYENNE, null);
        tache.ajouterEtiquette("e".repeat(255));
        assertEquals(1, tache.getEtiquettes().size());
        assertDoesNotThrow(() -> new Commentaire(tache,
                new Utilisateur("Alice", "alice@example.fr"), "c".repeat(1000)));
        assertDoesNotThrow(() -> new Projet("p".repeat(255)));
    }
}
