package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Un utilisateur, enregistré dans la table UTILISATEUR.
 * Au jour 1 c'était un record ; un record ne peut pas être une entité JPA
 * (champs final, pas de constructeur sans argument) : on repasse à une classe.
 */
@Entity
public class Utilisateur {

    private static final Pattern EMAIL_VALIDE = Pattern.compile(
            "[a-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[a-z0-9!#$%&'*+/=?^_`{|}~-]+)*"
                    + "@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"
                    + "(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+");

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
        if (nom.trim().length() > 255) {
            throw new IllegalArgumentException("Le nom ne doit pas dépasser 255 caractères");
        }
        String emailNormalise = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (emailNormalise.length() > 254 || !EMAIL_VALIDE.matcher(emailNormalise).matches()
                || emailNormalise.indexOf('@') > 64) {
            throw new IllegalArgumentException("Email invalide : " + email);
        }
        this.nom = nom.trim();
        this.email = emailNormalise;   // même valeur normalisée pour la requête et la contrainte UNIQUE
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
