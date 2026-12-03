package fr.codingfactory.kanban.exception;

public class EmailDejaUtiliseException extends KanbanException {
    public EmailDejaUtiliseException(String email) {
        super("L'email " + email + " est déjà utilisé");
    }
}
