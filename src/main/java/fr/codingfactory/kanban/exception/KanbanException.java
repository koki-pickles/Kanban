package fr.codingfactory.kanban.exception;

/** Exception mère de toutes les erreurs métier du Kanban. */
public class KanbanException extends RuntimeException {

    public KanbanException(String message) {
        super(message);
    }
}
