package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.*;
import fr.codingfactory.kanban.repository.ChangementStatutRepository;
import fr.codingfactory.kanban.repository.CommentaireRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Logique métier des tâches : c'est la seule classe qui manipule TacheRepository.
 * Règle d'or : après chaque modification d'une tâche, taches.save(t) envoie l'UPDATE.
 */
@Service
public class TacheService {

    private final TacheRepository taches;
    private final CommentaireRepository commentaires;
    private final UtilisateurService utilisateurs;
    private final ChangementStatutRepository changementsStatut;

    public TacheService(TacheRepository taches, CommentaireRepository commentaires,
                        UtilisateurService utilisateurs, ChangementStatutRepository changementsStatut) {
        this.taches = taches;
        this.commentaires = commentaires;
        this.utilisateurs = utilisateurs;
        this.changementsStatut = changementsStatut;
    }

    /** Toutes les tâches, dans l'ordre naturel (priorité puis échéance). */
    public List<Tache> lister() {
        return taches.findAll().stream().sorted().toList();
    }

    public List<Tache> parStatut(Statut statut) {
        return taches.findByStatut(statut).stream().sorted().toList();
    }

    public Tache trouver(Long id) {
        return taches.findById(id).orElseThrow(() -> new TacheIntrouvableException(id));
    }

    public Tache creer(String titre, String description, Priorite priorite, LocalDate echeance,
                       String... etiquettes) {
        Tache t = new Tache(titre, description, priorite, echeance);
        for (String e : etiquettes) {
            t.ajouterEtiquette(e);
        }
        return taches.save(t);      // INSERT : la base attribue l'id
    }

    public Tache modifier(Long id,
                          String titre,
                          String description,
                          Priorite priorite,
                          LocalDate echeance) {

        Tache t = trouver(id);

        t.setTitre(titre);
        t.setDescription(description);
        t.setPriorite(priorite);
        t.setEcheance(echeance);

        return taches.save(t);
    }

    /** Peut lever TransitionInvalideException (règle du jour 1). */
    @Transactional
    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        Statut ancien = t.getStatut();
        t.changerStatut(nouveau);
        if (ancien != nouveau) {
            taches.save(t);
            changementsStatut.save(
                    new ChangementStatut(t, ancien, nouveau)
            );
        }
        return t;
    }

    public List<ChangementStatut> historique(Long tacheId) {
        trouver(tacheId);
        return changementsStatut
                .findByTacheIdOrderByDateAscIdAsc(tacheId);
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        t.assigner(u);
        return taches.save(t);
    }

    /** Supprime aussi les commentaires de la tâche (cascade, bonus US-6). */
    public void supprimer(Long id) {
        if (!taches.existsById(id)) {
            throw new TacheIntrouvableException(id);
        }
        taches.deleteById(id);
    }

    public long compter() {
        return taches.count();
    }

    public long compterParStatut(Statut statut) {
        return taches.countByStatut(statut);
    }

    /** US-4 : les tâches d'un utilisateur. */
    public List<Tache> assigneesA(Long utilisateurId) {
        if (!utilisateurs.existe(utilisateurId)) {
            throw new UtilisateurIntrouvableException(utilisateurId);
        }
        return taches.findByAssigneId(utilisateurId).stream().sorted().toList();
    }

    public List<Tache> parMotDuTitre(String mot) {
        return taches.findByTitreContainingIgnoreCase(mot).stream().sorted().toList();
    }

    /**
     * US-4 : recherche multicritère. Chaque critère est facultatif :
     * null ou chaîne vide = critère ignoré.
     */
    public List<Tache> rechercher(Statut statut, Priorite priorite, Long assigneId,
                                  String mot, String etiquette) {
        String motNettoye = videEnNull(mot);
        String etiquetteNettoyee = videEnNull(etiquette);
        if (etiquetteNettoyee != null) {
            etiquetteNettoyee = etiquetteNettoyee.toLowerCase();   // stockées en minuscules
        }
        return taches.rechercher(statut, priorite, assigneId, motNettoye, etiquetteNettoyee)
                .stream().sorted().toList();
    }

    private static String videEnNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    // ---------- Bonus US-6 : commentaires ----------

    public Commentaire commenter(Long tacheId, Long auteurId, String texte) {
        Tache t = trouver(tacheId);
        Utilisateur auteur = utilisateurs.trouver(auteurId);
        return commentaires.save(new Commentaire(t, auteur, texte));
    }

    public List<Commentaire> commentaires(Long tacheId) {
        return commentaires.findByTacheIdOrderByDateAsc(tacheId);
    }

    public long compterCommentaires() {
        return commentaires.count();
    }

    /** Les statistiques du jour 1, calculées avec des streams. */
    public Statistiques statistiques() {
        return new Statistiques(taches.findAll());
    }

    /** US-9 : charge par personne, calculée par la base. */
    public List<ChargeUtilisateur> chargeParUtilisateur() { return
            taches.chargeParUtilisateur(); }

    /** US-9 : tâches en retard, calculées par la base. */
    public List<Tache> enRetard() {
        return taches.enRetard(LocalDate.now()); }
}
