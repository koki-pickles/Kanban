package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Logique métier des utilisateurs.
 * Le stockage est délégué au repository JPA : les données sont en base H2.
 */
@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurs;

    public UtilisateurService(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    public List<Utilisateur> lister() {
        return utilisateurs.findAll();
    }

    public Utilisateur creer(String nom, String email) {
        Utilisateur utilisateur = new Utilisateur(nom, email);
        if (utilisateurs.existsByEmailIgnoreCase(utilisateur.getEmail())) {
            throw new EmailDejaUtiliseException(utilisateur.getEmail());
        }
        return utilisateurs.save(utilisateur);   // save renvoie l'entité avec son id
    }

    public Utilisateur trouver(Long id) {
        return utilisateurs.findById(id).orElseThrow(() -> new UtilisateurIntrouvableException(id));
    }

    public boolean existe(Long id) {
        return utilisateurs.existsById(id);
    }

    public long compter() {
        return utilisateurs.count();
    }
}
