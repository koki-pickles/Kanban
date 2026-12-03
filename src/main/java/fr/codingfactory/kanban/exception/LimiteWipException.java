package fr.codingfactory.kanban.exception;

public class LimiteWipException extends KanbanException {

    public LimiteWipException(String nom, int limite) {

        super("Limite WIP atteinte pour " + nom
                + " : maximum " + limite
                + " tâches en cours.");
    }
}