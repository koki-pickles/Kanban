package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.exception.TransitionInvalideException;
import fr.codingfactory.kanban.repository.Identifiable;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;

/**
 * Une tâche du Kanban. Elle est mutable (statut, assignation, priorité) :
 * ce ne peut donc pas être un record.
 */
public class Tache implements Identifiable<Long>, Comparable<Tache> {

    /**
     * Ordre naturel : priorité décroissante, puis échéance la plus proche
     * (les tâches sans échéance en dernier), puis identifiant.
     * Le dernier critère garantit que compareTo ne renvoie 0 que pour
     * deux tâches égales au sens de equals (même id).
     */
    private static final Comparator<Tache> ORDRE_NATUREL =
            Comparator.comparing(Tache::getPriorite).reversed()
                    .thenComparing(Tache::getEcheance,
                                   Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Tache::getId);

    private final Long id;
    private String titre;
    private String description;
    private Statut statut = Statut.A_FAIRE;
    private Priorite priorite;
    private LocalDate echeance;          // peut être null
    private Utilisateur assigne;         // peut être null
    private final Set<String> etiquettes = new TreeSet<>();

    public Tache(Long id, String titre, Priorite priorite) {
        this(id, titre, "", priorite, null);
    }

    public Tache(Long id, String titre, String description,
                 Priorite priorite, LocalDate echeance) {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant est obligatoire");
        }
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        if (priorite == null) {
            throw new IllegalArgumentException("La priorité est obligatoire");
        }
        this.id = id;
        this.titre = titre;
        this.description = description;
        this.priorite = priorite;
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
     * Une violation lève TransitionInvalideException (-> 409 dans l'API).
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
        etiquettes.add(etiquette.trim().toLowerCase());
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

    @Override
    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public Statut getStatut() { return statut; }
    public Priorite getPriorite() { return priorite; }
    public LocalDate getEcheance() { return echeance; }
    public Utilisateur getAssigne() { return assigne; }

    /** Vue non modifiable : on ne peut pas contourner ajouterEtiquette. */
    public Set<String> getEtiquettes() {
        return Collections.unmodifiableSet(etiquettes);
    }

    public void setTitre(String titre) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        this.titre = titre;
    }

    public void setDescription(String description) { this.description = description; }
    public void setPriorite(Priorite priorite) { this.priorite = priorite; }
    public void setEcheance(LocalDate echeance) { this.echeance = echeance; }

    // ---------- equals / hashCode / compareTo / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tache autre)) return false;
        return id.equals(autre.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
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
