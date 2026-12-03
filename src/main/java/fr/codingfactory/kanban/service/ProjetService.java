package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.repository.ProjetRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Bonus US-5 : les projets et leurs tâches. */
@Service
public class ProjetService {

    private final ProjetRepository projets;
    private final TacheRepository taches;
    private final TacheService tacheService;

    public ProjetService(ProjetRepository projets, TacheRepository taches, TacheService tacheService) {
        this.projets = projets;
        this.taches = taches;
        this.tacheService = tacheService;
    }

    public Projet creer(String nom) {
        return projets.save(new Projet(nom));
    }

    public List<Projet> lister() {
        return projets.findAll();
    }

    public Projet trouver(Long id) {
        return projets.findById(id)
                .orElseThrow(() -> new KanbanException("Projet #" + id + " introuvable"));
    }

    /** La clé étrangère est dans TACHE : c'est la tâche qu'on modifie et qu'on sauvegarde. */
    public Tache ajouterTache(Long projetId, Long tacheId) {
        Projet p = trouver(projetId);
        Tache t = tacheService.trouver(tacheId);
        t.setProjet(p);
        return taches.save(t);
    }

    /** Par une requête, et pas par p.getTaches() : la liste est LAZY et ne serait pas chargée. */
    public List<Tache> taches(Long projetId) {
        trouver(projetId);
        return taches.findByProjetId(projetId).stream().sorted().toList();
    }

    /** cascade = ALL : supprime aussi les tâches du projet (et leurs commentaires). */
    public void supprimer(Long projetId) {
        if (!projets.existsById(projetId)) {
            throw new KanbanException("Projet #" + projetId + " introuvable");
        }
        projets.deleteById(projetId);
    }

    public long compter() {
        return projets.count();
    }
}
