package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**
 * Un utilisateur, enregistré dans la table UTILISATEUR.
 * Au jour 1 c'était un record ; un record ne peut pas être une entité JPA
 * (champs final, pas de constructeur sans argument) : on repasse à une classe.
 */
@Entity
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // la base attribue l'id
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false, unique = true)
    private String email;

    /** Réservé à JPA : Hibernate crée l'objet vide puis remplit les champs. */
    protected Utilisateur() {
    }

    /** Pas d'id : il est attribué par la base au premier save. */
    public Utilisateur(String nom, String email) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Email invalide : " + email);
        }
        this.nom = nom;
        this.email = email.toLowerCase();   // comme la vérification IgnoreCase : la contrainte UNIQUE suit
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getEmail() { return email; }

    /**
     * Égalité par id, seulement une fois l'entité enregistrée :
     * deux utilisateurs pas encore sauvegardés (id null) ne sont jamais égaux.
     * getId() plutôt que autre.id : l'autre objet peut être un proxy Hibernate.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Utilisateur autre)) return false;
        return id != null && id.equals(autre.getId());
    }

    /** Constant : le hashCode ne doit pas changer quand l'id passe de null à 1. */
    @Override
    public int hashCode() {
        return Utilisateur.class.hashCode();
    }

    @Override
    public String toString() {
        return nom + " <" + email + ">";
    }
}
