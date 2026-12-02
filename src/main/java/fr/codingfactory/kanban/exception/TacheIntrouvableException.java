package fr.codingfactory.kanban.exception;

public class TacheIntrouvableException extends KanbanException {

    public TacheIntrouvableException(Long id) {
        super("Tâche #" + id + " introuvable");
    }
}
