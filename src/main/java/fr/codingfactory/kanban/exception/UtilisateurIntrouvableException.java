package fr.codingfactory.kanban.exception;

public class UtilisateurIntrouvableException extends KanbanException {

    public UtilisateurIntrouvableException(Long id) {
        super("Utilisateur #" + id + " introuvable");
    }
}
