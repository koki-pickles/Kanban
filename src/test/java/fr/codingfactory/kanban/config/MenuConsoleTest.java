package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.TacheService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MenuConsoleTest {

    private String executer(String saisie, TacheService service) {
        var entreeAvant = System.in;
        var sortieAvant = System.out;
        var capture = new ByteArrayOutputStream();
        try (var sortie = new PrintStream(capture, true, StandardCharsets.UTF_8)) {
            System.setIn(new ByteArrayInputStream(saisie.getBytes(StandardCharsets.UTF_8)));
            System.setOut(sortie);
            assertDoesNotThrow(() -> new MenuConsole(service).run());
        } finally {
            System.setIn(entreeAvant);
            System.setOut(sortieAvant);
        }
        return capture.toString(StandardCharsets.UTF_8);
    }

    @Test
    void quitteSurZeroSansAppelerLeService() {
        TacheService service = mock(TacheService.class);
        executer("0\n", service);
        verifyNoInteractions(service);
    }

    @Test
    void gereLaFinDeSaisieDansLeMenuEtDansUnFormulaire() {
        TacheService service = mock(TacheService.class);
        assertTrue(executer("", service).contains("Fin de la saisie"));
        assertTrue(executer("2\nTitre\n", service).contains("Fin de la saisie"));
        verifyNoInteractions(service);
    }

    @Test
    void refuseUnePageNegativeAvantLaConversionEnIndex() {
        TacheService service = mock(TacheService.class);
        String sortie = executer("5\nid\n1\n-2147483648\n0\n", service);
        assertTrue(sortie.contains("Le numéro de page doit être supérieur ou égal à 1"));
        verifyNoInteractions(service);
    }

    @Test
    void transmetLeTriEtLaPaginationAuService() {
        TacheService service = mock(TacheService.class);
        Tache tache = new Tache("Test", null, Priorite.MOYENNE, null);
        when(service.listerPage(0, 2, "titre", true))
                .thenReturn(new PageImpl<>(List.of(tache), PageRequest.of(0, 2), 1));
        String sortie = executer("5\ntitre\n1\n1\n2\n0\n", service);
        verify(service).listerPage(0, 2, "titre", true);
        assertTrue(sortie.contains("Page 1 / 1"));
        assertTrue(sortie.contains("Total : 1 tâche(s)"));
    }

    @Test
    void accepteLesIdentifiantsLong() {
        TacheService service = mock(TacheService.class);
        when(service.changerStatut(3_000_000_000L, Statut.EN_COURS))
                .thenReturn(new Tache("Test", null, Priorite.MOYENNE, null));
        executer("3\n3000000000\nEN_COURS\n0\n", service);
        verify(service).changerStatut(3_000_000_000L, Statut.EN_COURS);
    }

    @Test
    void transmetLAssignationAuService() {
        TacheService service = mock(TacheService.class);
        Tache tache = new Tache("Test", null, Priorite.MOYENNE, null);
        tache.assigner(new Utilisateur("Alice", "alice@test.fr"));
        when(service.assigner(1L, 2L)).thenReturn(tache);
        String sortie = executer("6\n1\n2\n0\n", service);
        verify(service).assigner(1L, 2L);
        assertTrue(sortie.contains("Assignée à Alice"));
    }
}
