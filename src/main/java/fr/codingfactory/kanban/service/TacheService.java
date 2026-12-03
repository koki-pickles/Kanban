package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.LimiteWipException;
import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.*;
import fr.codingfactory.kanban.repository.ChangementStatutRepository;
import fr.codingfactory.kanban.repository.CommentaireRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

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
    private final int limiteWip;

    public TacheService(TacheRepository taches, CommentaireRepository commentaires,
                        UtilisateurService utilisateurs, ChangementStatutRepository changementsStatut,
                        @Value("${kanban.wip.limite-par-personne}") int limiteWip) {
        this.taches = taches;
        this.commentaires = commentaires;
        this.utilisateurs = utilisateurs;
        this.changementsStatut = changementsStatut;
        this.limiteWip = limiteWip;
    }

    /** Toutes les tâches, dans l'ordre naturel (priorité puis échéance). */
    public List<Tache> lister() {
        return taches.findAll().stream().sorted().toList();
    }

    // US-11 : tri et pagination des tâches
    public Page<Tache> listerPage(int numeroPage, int taillePage,
                                 String champTri, boolean croissant) {
        if (numeroPage < 0 || taillePage <= 0) {
            throw new IllegalArgumentException("Numéro ou taille de page invalide");
        }

        if (champTri == null || !List.of("id", "titre", "echeance").contains(champTri)) {
            throw new IllegalArgumentException("Champ de tri invalide");
        }

        Sort.Direction direction = croissant ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort tri = Sort.by(direction, champTri);
        if (!"id".equals(champTri)) {
            tri = tri.and(Sort.by("id"));
        }
        Pageable pageable = PageRequest.of(numeroPage, taillePage, tri);

        return taches.findAll(pageable);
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

        // US-10 : vérifier la capacité avant le passage en cours.
        if (ancien != Statut.EN_COURS && nouveau == Statut.EN_COURS && t.getAssigne() != null) {
            verifierLimiteWip(t.getAssigne());
        }

        t.changerStatut(nouveau);

        // US-8 : conserver l'historique.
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

    @Transactional
    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        boolean memeUtilisateur = t.getAssigne() != null
                && Objects.equals(t.getAssigne().getId(), u.getId());

        // US-10 : vérifier la capacité avant de modifier l'assignation.
        if (t.getStatut() == Statut.EN_COURS && !memeUtilisateur) {
            verifierLimiteWip(u);
        }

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
            etiquetteNettoyee = etiquetteNettoyee.toLowerCase(Locale.ROOT);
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
        trouver(tacheId);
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
    public List<ChargeUtilisateur> chargeParUtilisateur() {
        return taches.chargeParUtilisateur();
    }

    /** US-9 : tâches en retard, calculées par la base. */
    public List<Tache> enRetard() {
        return taches.enRetard(LocalDate.now());
    }

    // ---------- US-10 : limite de tâches en cours par personne ----------

    public int getLimiteWip() {
        return limiteWip;
    }

    public long compterEnCoursPour(Long utilisateurId) {
        return taches.countByAssigneIdAndStatut(utilisateurId, Statut.EN_COURS);
    }

    private void verifierLimiteWip(Utilisateur utilisateur) {
        long nombre = compterEnCoursPour(utilisateur.getId());
        if (nombre >= limiteWip) {
            throw new LimiteWipException(utilisateur.getNom(), limiteWip);
        }
    }
}
