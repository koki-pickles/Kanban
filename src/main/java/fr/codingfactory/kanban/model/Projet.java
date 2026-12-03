package fr.codingfactory.kanban.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;

import java.util.ArrayList;
import java.util.List;

/**
 * Bonus US-5 : un projet regroupe des tâches.
 * La clé étrangère est dans TACHE (projet_id) : Tache.projet est le côté propriétaire,
 * cette liste n'est que le côté inverse (mappedBy). Elle sert à la cascade de suppression.
 */
@Entity
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    /**
     * Chargée tardivement (LAZY, valeur par défaut d'un @OneToMany) : pas de getter.
     * Pour lire les tâches d'un projet, passer par TacheRepository.findByProjetId.
     */
    @OneToMany(mappedBy = "projet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tache> taches = new ArrayList<>();

    protected Projet() {
    }

    public Projet(String nom) {
        setNom(nom);
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }

    public void setNom(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        if (nom.length() > 255) {
            throw new IllegalArgumentException("Le nom ne doit pas dépasser 255 caractères");
        }
        this.nom = nom;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Projet autre)) return false;
        return id != null && id.equals(autre.getId());
    }

    @Override
    public int hashCode() {
        return Projet.class.hashCode();
    }

    /** Ne lit pas la liste des tâches : elle n'est pas chargée (LazyInitializationException). */
    @Override
    public String toString() {
        return "Projet #" + id + " " + nom;
    }
}
