package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.exception.TransitionInvalideException;
import fr.codingfactory.kanban.repository.Identifiable;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class Tache implements Identifiable<Long>, Comparable<Tache> {

    // Priorité décroissante, puis échéance la plus proche, sans échéance en dernier
    private static final Comparator<Tache> ORDRE_NATUREL =
            Comparator.comparing(Tache::getPriorite).reversed()
                    .thenComparing(Tache::getEcheance,
                            Comparator.nullsLast(Comparator.naturalOrder()));

    private final Long id;
    private String titre;
    private String description;
    private Statut statut;
    private Priorite priorite;
    private LocalDate echeance;
    private Utilisateur assigne;
    private final Set<String> etiquettes = new HashSet<>();

    public Tache(Long id, String titre, String description, Priorite priorite, LocalDate echeance) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        this.id = id;
        this.titre = titre;
        this.description = description;
        this.priorite = Objects.requireNonNull(priorite, "La priorité est obligatoire");
        this.echeance = echeance;          // peut être null
        this.statut = Statut.A_FAIRE;      // toujours A_FAIRE à la création
    }

    // ---------- Méthodes métier ----------

    public void assigner(Utilisateur utilisateur) {
        this.assigne = utilisateur;        // null = désassigner
    }

    public void changerStatut(Statut nouveauStatut) {
        Objects.requireNonNull(nouveauStatut);
        // Règles codées avec des if : à refactoriser mardi avec le pattern State
        boolean retourEnArriere = statut == Statut.TERMINEE && nouveauStatut == Statut.A_FAIRE;
        boolean sautDirect = statut == Statut.A_FAIRE && nouveauStatut == Statut.TERMINEE;
        if (retourEnArriere || sautDirect) {
            throw new TransitionInvalideException(statut, nouveauStatut);
        }
        this.statut = nouveauStatut;
    }

    public void ajouterEtiquette(String etiquette) {
        if (etiquette != null && !etiquette.isBlank()) {
            etiquettes.add(etiquette);     // Set : pas de doublon
        }
    }

    public boolean estEnRetard() {
        return echeance != null
                && echeance.isBefore(LocalDate.now())
                && statut != Statut.TERMINEE;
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

    public Set<String> getEtiquettes() {
        return Collections.unmodifiableSet(etiquettes);
    }

    public void setPriorite(Priorite priorite) {
        this.priorite = Objects.requireNonNull(priorite);
    }

    public void setEcheance(LocalDate echeance) {
        this.echeance = echeance;
    }

    // ---------- equals / hashCode / compareTo / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tache autre)) return false;
        return Objects.equals(id, autre.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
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