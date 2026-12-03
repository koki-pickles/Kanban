package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.exception.TransitionInvalideException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Une tâche du Kanban, enregistrée dans la table TACHE.
 * Les méthodes métier du jour 1 sont inchangées : seules les annotations,
 * les constructeurs et equals / hashCode ont évolué.
 */
@Entity
public class Tache implements Comparable<Tache> {

    /**
     * Ordre naturel : priorité décroissante, puis échéance la plus proche
     * (les tâches sans échéance en dernier), puis identifiant.
     * L'id peut être null tant que la tâche n'est pas enregistrée : nullsLast.
     */
    private static final Comparator<Tache> ORDRE_NATUREL =
            Comparator.comparing(Tache::getPriorite).reversed()
                    .thenComparing(Tache::getEcheance,
                                   Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Tache::getId,
                                   Comparator.nullsLast(Comparator.naturalOrder()));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                     // plus final : Hibernate le remplit après l'INSERT

    @Column(nullable = false, length = 100)
    private String titre;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)         // "EN_COURS" en base, pas 1
    @Column(nullable = false)
    private Statut statut = Statut.A_FAIRE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priorite priorite;

    private LocalDate echeance;          // peut être null ; colonne DATE

    @ManyToOne                           // plusieurs tâches -> un utilisateur
    @JoinColumn(name = "assigne_id")     // clé étrangère vers UTILISATEUR
    private Utilisateur assigne;         // peut être null

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tache_etiquettes", joinColumns = @JoinColumn(name = "tache_id"))
    @Column(name = "etiquette")
    private Set<String> etiquettes = new HashSet<>();   // Hibernate la remplace par sa collection

    // ---------- Bonus US-5 et US-6 ----------

    @ManyToOne
    @JoinColumn(name = "projet_id")
    private Projet projet;               // peut être null

    /** Côté inverse : supprimer la tâche supprime ses commentaires. Jamais lue hors transaction. */
    @OneToMany(mappedBy = "tache", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Commentaire> commentaires = new ArrayList<>();


    @OneToMany(mappedBy = "tache", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChangementStatut> historique = new ArrayList<>();

    /** Réservé à JPA. */
    protected Tache() {
    }

    /** Pas d'id : la base l'attribue au premier save. */
    public Tache(String titre, String description, Priorite priorite, LocalDate echeance) {
        setTitre(titre);
        setDescription(description);
        setPriorite(priorite);
        this.echeance = echeance;
    }

    // ---------- Méthodes métier ----------

    public void assigner(Utilisateur utilisateur) {
        this.assigne = utilisateur;
    }

    /**
     * Change le statut en respectant deux règles :
     * une tâche terminée ne revient pas « à faire »,
     * une tâche « à faire » ne peut pas être terminée directement.
     */
    public void changerStatut(Statut nouveau) {
        if (nouveau == null) {
            throw new IllegalArgumentException("Le statut est obligatoire");
        }
        if (statut == Statut.TERMINEE && nouveau == Statut.A_FAIRE) {
            throw new TransitionInvalideException(statut, nouveau);
        }
        if (statut == Statut.A_FAIRE && nouveau == Statut.TERMINEE) {
            throw new TransitionInvalideException(statut, nouveau);
        }
        this.statut = nouveau;
    }

    public void ajouterEtiquette(String etiquette) {
        if (etiquette == null || etiquette.isBlank()) {
            throw new IllegalArgumentException("Étiquette vide");
        }
        String etiquetteNormalisee = etiquette.trim().toLowerCase(Locale.ROOT);
        if (etiquetteNormalisee.length() > 255) {
            throw new IllegalArgumentException("Une étiquette ne doit pas dépasser 255 caractères");
        }
        etiquettes.add(etiquetteNormalisee);
    }

    /** En retard : échéance dépassée et tâche non terminée. */
    public boolean estEnRetard() {
        return estEnRetard(LocalDate.now());
    }

    /** Variante qui facilite les tests : on fixe la date du jour. */
    public boolean estEnRetard(LocalDate aujourdhui) {
        return echeance != null
                && echeance.isBefore(aujourdhui)
                && statut != Statut.TERMINEE;
    }

    public boolean estTerminee() {
        return statut == Statut.TERMINEE;
    }

    // ---------- Getters / setters ----------

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public Statut getStatut() { return statut; }
    public Priorite getPriorite() { return priorite; }
    public LocalDate getEcheance() { return echeance; }
    public Utilisateur getAssigne() { return assigne; }
    public Projet getProjet() { return projet; }

    /** Copie triée et non modifiable : on ne peut pas contourner ajouterEtiquette. */
    public Set<String> getEtiquettes() {
        return Collections.unmodifiableSortedSet(new TreeSet<>(etiquettes));
    }

    public void setTitre(String titre) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        if (titre.length() > 100) {
            throw new IllegalArgumentException("Le titre ne doit pas dépasser 100 caractères");
        }
        this.titre = titre;
    }

    public void setDescription(String description) {
        if (description != null && description.length() > 1000) {
            throw new IllegalArgumentException("La description ne doit pas dépasser 1000 caractères");
        }
        this.description = description;
    }
    public void setPriorite(Priorite priorite) {
        if (priorite == null) {
            throw new IllegalArgumentException(
                    "La priorité est obligatoire");
        }
        this.priorite = priorite;
    }
    public void setEcheance(LocalDate echeance) { this.echeance = echeance; }
    public void setProjet(Projet projet) { this.projet = projet; }

    // ---------- equals / hashCode / compareTo / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tache autre)) return false;
        return id != null && id.equals(autre.getId());
    }

    @Override
    public int hashCode() {
        return Tache.class.hashCode();
    }

    @Override
    public int compareTo(Tache autre) {
        return ORDRE_NATUREL.compare(this, autre);
    }

    @Override
    public String toString() {
        return "#" + id + " [" + priorite + "] " + titre + " (" + statut + ")";
    }
}
