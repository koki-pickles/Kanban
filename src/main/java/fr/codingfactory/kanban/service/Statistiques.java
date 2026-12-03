package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Statistiques sur un ensemble de tâches. Contrainte du TP : aucune boucle, que des streams. */
public class Statistiques {

    private final List<Tache> taches;
    private final LocalDate aujourdhui;

    public Statistiques(Collection<Tache> taches) {
        this(taches, LocalDate.now());
    }

    /** Constructeur qui fixe la date du jour (utile pour les tests). */
    public Statistiques(Collection<Tache> taches, LocalDate aujourdhui) {
        this.taches = List.copyOf(taches);
        this.aujourdhui = aujourdhui;
    }

    /** Nombre de tâches par statut (les statuts vides n'apparaissent pas). */
    public Map<Statut, Long> nombreParStatut() {
        return taches.stream()
                .collect(Collectors.groupingBy(Tache::getStatut, Collectors.counting()));
    }

    /** Pour aller plus loin : tous les statuts, dans l'ordre de l'enum, y compris ceux à 0. */
    public Map<Statut, Long> nombreParStatutComplet() {
        Map<Statut, Long> compte = nombreParStatut();
        return Arrays.stream(Statut.values())
                .collect(Collectors.toMap(
                        Function.identity(),                  // clé : le statut
                        s -> compte.getOrDefault(s, 0L),      // valeur : son compte, ou 0
                        (a, b) -> a,                          // fusion : jamais utilisée
                        () -> new EnumMap<>(Statut.class)));  // Map à créer
    }

    /** Tâches en retard, de la plus ancienne échéance à la plus récente. */
    public List<Tache> enRetard() {
        return taches.stream()
                .filter(t -> t.estEnRetard(aujourdhui))
                .sorted(Comparator.comparing(Tache::getEcheance))
                .toList();
    }

    /** Nombre de tâches non terminées par personne (tâches non assignées ignorées). */
    public Map<Utilisateur, Long> chargeParUtilisateur() {
        return taches.stream()
                .filter(t -> t.getAssigne() != null)
                .filter(t -> !t.estTerminee())
                .collect(Collectors.groupingBy(Tache::getAssigne, Collectors.counting()));
    }

    /** Les n tâches non terminées les plus prioritaires (ordre naturel de Tache). */
    public List<Tache> plusPrioritaires(int n) {
        return taches.stream()
                .filter(t -> !t.estTerminee())
                .sorted()
                .limit(n)
                .toList();
    }

    /** Pourcentage de tâches terminées, 0 s'il n'y a aucune tâche. */
    public double tauxAvancement() {
        if (taches.isEmpty()) {
            return 0;
        }
        long terminees = taches.stream().filter(Tache::estTerminee).count();
        return terminees * 100.0 / taches.size();
    }

    /** Toutes les étiquettes utilisées, sans doublon, triées. */
    public Set<String> toutesLesEtiquettes() {
        return taches.stream()
                .flatMap(t -> t.getEtiquettes().stream())   // un Set par tâche -> un seul flux
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /**
     * Tâche non terminée dont l'échéance est la plus proche.
     * Les tâches déjà en retard sont incluses (ce sont les plus urgentes).
     * Variante « à venir uniquement » : ajouter
     * .filter(t -> !t.getEcheance().isBefore(aujourdhui))
     */
    public Optional<Tache> prochaineEcheance() {
        return taches.stream()
                .filter(t -> !t.estTerminee())
                .filter(t -> t.getEcheance() != null)
                .min(Comparator.comparing(Tache::getEcheance));
    }

    /** Une ligne par personne, avec l'identifiant pour distinguer les homonymes. */
    public String resumeParUtilisateur() {
        Map<Utilisateur, String> titresParUtilisateur = taches.stream()
                .filter(t -> t.getAssigne() != null)
                .collect(Collectors.groupingBy(
                        Tache::getAssigne,
                        Collectors.mapping(Tache::getTitre, Collectors.joining(", "))));
        Comparator<Utilisateur> ordre = Comparator.comparing(Utilisateur::getNom)
                .thenComparing(Utilisateur::getId, Comparator.nullsLast(Comparator.naturalOrder()));
        return titresParUtilisateur.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(ordre))
                .map(e -> e.getKey().getNom() + " (#" + e.getKey().getId() + ") : " + e.getValue())
                .collect(Collectors.joining("\n"));
    }

    // ---------- Pour aller plus loin ----------

    public Map<Boolean, List<Tache>> partitionRetard() {
        return taches.stream()
                .collect(Collectors.partitioningBy(t -> t.estEnRetard(aujourdhui)));
    }

    /** Nombre moyen de jours avant l'échéance, par priorité (négatif = en retard). */
    public Map<Priorite, Double> delaiMoyenParPriorite() {
        return taches.stream()
                .filter(t -> t.getEcheance() != null)
                .collect(Collectors.groupingBy(
                        Tache::getPriorite,
                        () -> new EnumMap<>(Priorite.class),
                        Collectors.averagingLong(
                                t -> ChronoUnit.DAYS.between(aujourdhui, t.getEcheance()))));
    }
}
