package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Statistiques sur un ensemble de tâches. Aucune boucle : uniquement des streams. */
public class Statistiques {

    private final List<Tache> taches;

    public Statistiques(Collection<Tache> taches) {
        this.taches = List.copyOf(taches);
    }

    /** Nombre de tâches dans chaque colonne (EnumMap : statuts dans l'ordre de l'enum). */
    public Map<Statut, Long> nombreParStatut() {
        return taches.stream()
                .collect(Collectors.groupingBy(Tache::getStatut,
                        () -> new EnumMap<>(Statut.class),
                        Collectors.counting()));
    }

    /** Tâches en retard, de la plus ancienne échéance à la plus récente. */
    public List<Tache> enRetard() {
        return taches.stream()
                .filter(Tache::estEnRetard)
                .sorted(Comparator.comparing(Tache::getEcheance))
                .toList();
    }

    /** Nombre de tâches non terminées par personne (tâches non assignées ignorées). */
    public Map<Utilisateur, Long> chargeParUtilisateur() {
        return taches.stream()
                .filter(t -> t.getAssigne() != null)
                .filter(t -> t.getStatut() != Statut.TERMINEE)
                .collect(Collectors.groupingBy(Tache::getAssigne, Collectors.counting()));
    }

    /** Les n tâches non terminées les plus prioritaires (ordre de compareTo). */
    public List<Tache> plusPrioritaires(int n) {
        return taches.stream()
                .filter(t -> t.getStatut() != Statut.TERMINEE)
                .sorted()
                .limit(n)
                .toList();
    }

    /** Pourcentage de tâches terminées (0 si aucune tâche). */
    public double tauxAvancement() {
        if (taches.isEmpty()) {
            return 0;
        }
        long terminees = taches.stream()
                .filter(t -> t.getStatut() == Statut.TERMINEE)
                .count();
        return terminees * 100.0 / taches.size();
    }

    /** Toutes les étiquettes utilisées, triées alphabétiquement. */
    public Set<String> toutesLesEtiquettes() {
        return taches.stream()
                .flatMap(t -> t.getEtiquettes().stream())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** Tâche non terminée dont l'échéance est la plus proche. */
    public Optional<Tache> prochaineEcheance() {
        return taches.stream()
                .filter(t -> t.getStatut() != Statut.TERMINEE)
                .filter(t -> t.getEcheance() != null)
                .min(Comparator.comparing(Tache::getEcheance));
    }

    /** Une ligne par personne : « Alice : Tâche A, Tâche B ». */
    public String resumeParUtilisateur() {
        Map<String, String> titresParNom = taches.stream()
                .filter(t -> t.getAssigne() != null)
                .collect(Collectors.groupingBy(t -> t.getAssigne().nom(),
                        TreeMap::new,
                        Collectors.mapping(Tache::getTitre, Collectors.joining(", "))));

        return titresParNom.entrySet().stream()
                .map(e -> e.getKey() + " : " + e.getValue())
                .collect(Collectors.joining("\n"));
    }
}
