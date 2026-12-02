package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.Repository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Logique métier des tâches : c'est la seule classe qui manipule le repository.
 * Aujourd'hui, le repository est en mémoire (jour 1) : tout est perdu à l'arrêt.
 */
@Service
public class TacheService {

    private final Repository<Tache, Long> taches;
    private final UtilisateurService utilisateurs;
    private final AtomicLong sequence = new AtomicLong();     // générateur d'id

    public TacheService(Repository<Tache, Long> taches, UtilisateurService utilisateurs) {
        this.taches = taches;
        this.utilisateurs = utilisateurs;
    }

    /** Toutes les tâches, dans l'ordre naturel (priorité puis échéance). */
    public List<Tache> lister() {
        return taches.findAll().stream().sorted().toList();
    }

    public List<Tache> parStatut(Statut statut) {
        return taches.findAll(t -> t.getStatut() == statut).stream().sorted().toList();
    }

    public Tache trouver(Long id) {
        return taches.findById(id).orElseThrow(() -> new TacheIntrouvableException(id));
    }

    public Tache creer(String titre, String description, Priorite priorite, LocalDate echeance,
                       String... etiquettes) {
        Tache t = new Tache(sequence.incrementAndGet(), titre, description, priorite, echeance);
        for (String e : etiquettes) {
            t.ajouterEtiquette(e);
        }
        taches.save(t);
        return t;
    }

    /** Peut lever TransitionInvalideException (règle du jour 1). */
    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        t.changerStatut(nouveau);
        return t;
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        t.assigner(u);
        return t;
    }

    public void supprimer(Long id) {
        if (!taches.deleteById(id)) {
            throw new TacheIntrouvableException(id);
        }
    }

    public long compter() {
        return taches.count();
    }

    /** Les statistiques du jour 1, calculées avec des streams. */
    public Statistiques statistiques() {
        return new Statistiques(taches.findAll());
    }
}
