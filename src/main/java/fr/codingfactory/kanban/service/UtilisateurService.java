package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.Repository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Logique métier des utilisateurs.
 * Le stockage est délégué au repository (en mémoire pour l'instant).
 */
@Service
public class UtilisateurService {

    private final Repository<Utilisateur, Long> utilisateurs;
    private final AtomicLong sequence = new AtomicLong();     // générateur d'id (1, 2, 3...)

    public UtilisateurService(Repository<Utilisateur, Long> utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    public List<Utilisateur> lister() {
        return utilisateurs.findAll();
    }

    public Utilisateur creer(String nom, String email) {
        boolean pris = !utilisateurs.findAll(u -> u.email().equalsIgnoreCase(email)).isEmpty();
        if (pris) {
            throw new EmailDejaUtiliseException(email);
        }
        Utilisateur u = new Utilisateur(sequence.incrementAndGet(), nom, email);
        utilisateurs.save(u);
        return u;
    }

    public Utilisateur trouver(Long id) {
        return utilisateurs.findById(id).orElseThrow(() -> new UtilisateurIntrouvableException(id));
    }

    public long compter() {
        return utilisateurs.count();
    }
}
