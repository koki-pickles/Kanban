package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.repository.Identifiable;

/**
 * Un utilisateur ne change pas après sa création : un record suffit.
 * Le record génère le constructeur, les accesseurs id(), nom(), email(),
 * ainsi que equals, hashCode et toString.
 */
public record Utilisateur(Long id, String nom, String email) implements Identifiable<Long> {

    /** Constructeur compact : il valide les paramètres avant l'affectation automatique. */
    public Utilisateur {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant est obligatoire");
        }
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Email invalide : " + email);
        }
    }

    /** Le record fournit id() ; l'interface Identifiable exige getId(). */
    @Override
    public Long getId() {
        return id;
    }
}
