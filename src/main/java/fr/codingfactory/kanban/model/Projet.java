package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.repository.Identifiable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Projet implements Identifiable<Long> {

    private final Long id;
    private String nom;
    private final List<Tache> taches = new ArrayList<>();

    public Projet(Long id, String nom) {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant est obligatoire");
        }
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        this.id = id;
        this.nom = nom;
    }

    /** @return false si la tâche était déjà dans le projet */
    public boolean ajouterTache(Tache tache) {
        if (tache == null) {
            throw new IllegalArgumentException("Tâche nulle");
        }
        if (taches.contains(tache)) {      // contains s'appuie sur equals (id)
            return false;
        }
        return taches.add(tache);
    }

    public void retirerTache(Long idTache) {
        boolean retiree = taches.removeIf(t -> t.getId().equals(idTache));
        if (!retiree) {
            throw new TacheIntrouvableException(idTache);
        }
    }

    /** Vue non modifiable : on ne peut ajouter une tâche que par ajouterTache. */
    public List<Tache> getTaches() {
        return Collections.unmodifiableList(taches);
    }

    @Override
    public Long getId() { return id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Projet autre)) return false;
        return id.equals(autre.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Projet #" + id + " " + nom + " (" + taches.size() + " tâches)";
    }
}
