package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.repository.Identifiable;

public record Utilisateur(Long id, String nom, String email) implements Identifiable<Long> {

    // Constructeur compact : pas de parenthèses, les champs sont affectés automatiquement après
    public Utilisateur {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de l'utilisateur ne peut pas être vide");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Email invalide : " + email);
        }
    }

    @Override
    public Long getId() {
        return id;
    }
}