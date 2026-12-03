package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

/** Bonus US-6 : un commentaire écrit par un utilisateur sur une tâche. */
@Entity
public class Commentaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String texte;

    @Column(name = "date_commentaire", nullable = false)   // DATE est un mot réservé SQL
    private LocalDateTime date;

    @ManyToOne
    @JoinColumn(name = "auteur_id", nullable = false)
    private Utilisateur auteur;

    @ManyToOne
    @JoinColumn(name = "tache_id", nullable = false)
    private Tache tache;

    protected Commentaire() {
    }

    public Commentaire(Tache tache, Utilisateur auteur, String texte) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Le commentaire est vide");
        }
        if (texte.length() > 1000) {
            throw new IllegalArgumentException("Le commentaire ne doit pas dépasser 1000 caractères");
        }
        if (tache == null || auteur == null) {
            throw new IllegalArgumentException("Tâche et auteur obligatoires");
        }
        this.tache = tache;
        this.auteur = auteur;
        this.texte = texte;
        this.date = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTexte() { return texte; }
    public LocalDateTime getDate() { return date; }
    public Utilisateur getAuteur() { return auteur; }
    public Tache getTache() { return tache; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Commentaire autre)) return false;
        return id != null && id.equals(autre.getId());
    }

    @Override
    public int hashCode() {
        return Commentaire.class.hashCode();
    }

    @Override
    public String toString() {
        return auteur.getNom() + " : " + texte;
    }
}
