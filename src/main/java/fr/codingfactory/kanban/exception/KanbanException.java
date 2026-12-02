package fr.codingfactory.kanban.exception;

/**
 * Racine des exceptions métier. Elle hérite de RuntimeException :
 * l'appelant n'est pas obligé de l'attraper (exception non vérifiée).
 */
public class KanbanException extends RuntimeException {
    public KanbanException(String message) {
        super(message);
    }
}
