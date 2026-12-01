package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.repository.Identifiable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Projet implements Identifiable<Long> {

    private final Long id;
    private String nom;
    private final List<Tache> taches = new ArrayList<>();

    public Projet(Long id, String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du projet est obligatoire");
        }
        this.id = id;
        this.nom = nom;
    }

    public void ajouterTache(Tache tache) {
        Objects.requireNonNull(tache);
        if (taches.contains(tache)) {      // utilise equals → comparaison par id
            throw new IllegalArgumentException("La tâche #" + tache.getId() + " est déjà dans le projet");
        }
        taches.add(tache);
    }

    public boolean retirerTache(Long id) {
        return taches.removeIf(t -> t.getId().equals(id));
    }

    public List<Tache> getTaches() {
        return Collections.unmodifiableList(taches);
    }

    @Override
    public Long getId() { return id; }
    public String getNom() { return nom; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Projet autre)) return false;
        return Objects.equals(id, autre.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "Projet #" + id + " " + nom + " (" + taches.size() + " tâches)";
    }
}