package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.service.ChargeUtilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * Une interface sans implémentation : Spring Data la génère au démarrage.
 * JpaRepository fournit déjà save, findById, findAll, existsById, deleteById, count...
 */
public interface TacheRepository extends JpaRepository<Tache, Long> {

    // ---------- Bonus : supprimer le N + 1 avec @EntityGraph ----------
    // On redéclare findAll uniquement pour y poser l'annotation :
    // étiquettes, assigné et projet arrivent dans la MÊME requête (left join).

    /** Utilisé par TacheService.lister() : 1 requête au lieu de 1 + N. */
    @Override
    @EntityGraph(attributePaths = {"etiquettes", "assigne", "projet"})
    List<Tache> findAll();

    /** Utilisé par TacheService.listerPage() (US-11) : 1 requête + 1 count. */
    @Override
    @EntityGraph(attributePaths = {"etiquettes", "assigne", "projet"})
    Page<Tache> findAll(Pageable pageable);

    // ---------- Méthodes dérivées : la requête est déduite du nom ----------

    /** where t.statut = ? */
    List<Tache> findByStatut(Statut statut);

    /** where t.assigne.id = ? (on suit la relation assigne, puis son champ id) */
    List<Tache> findByAssigneId(Long utilisateurId);

    /** where upper(t.titre) like upper('%mot%') */
    List<Tache> findByTitreContainingIgnoreCase(String mot);

    /** select count(t) ... where t.statut = ? */
    long countByStatut(Statut statut);

    /** US-10 : nombre de tâches d'un utilisateur pour un statut. */
    long countByAssigneIdAndStatut(
        Long utilisateurId, Statut statut);

    /** Bonus US-5 : where t.projet.id = ? */
    List<Tache> findByProjetId(Long projetId);

    // ---------- JPQL : recherche multicritère, chaque critère null est ignoré ----------

    @EntityGraph(attributePaths = {"etiquettes", "assigne", "projet"})
    @Query("""
            select distinct t from Tache t
              left join t.assigne a
              left join t.etiquettes e
            where (:statut is null or t.statut = :statut)
              and (:priorite is null or t.priorite = :priorite)
              and (:assigneId is null or a.id = :assigneId)
              and (:mot is null or lower(t.titre) like lower(concat('%', :mot, '%')))
              and (:etiquette is null or e = :etiquette)
            """)
    List<Tache> rechercher(@Param("statut") Statut statut,
                           @Param("priorite") Priorite priorite,
                           @Param("assigneId") Long assigneId,
                           @Param("mot") String mot,
                           @Param("etiquette") String etiquette);


    // ---------- US-9 : statistiques calculées par la base ----------

    @Query("""
            select new fr.codingfactory.kanban.service.ChargeUtilisateur(a.id, a.nom, count(t))
            from Tache t join t.assigne a
            where t.statut <> fr.codingfactory.kanban.model.Statut.TERMINEE
            group by a.id, a.nom
            order by a.nom, a.id
            """)
    List<ChargeUtilisateur> chargeParUtilisateur();


    @Query("""
            select t from Tache t
            where t.echeance < :aujourdhui
              and t.statut <> fr.codingfactory.kanban.model.Statut.TERMINEE
            order by t.echeance, t.id
            """)
    List<Tache> enRetard(@Param("aujourdhui") LocalDate aujourdhui);
}
