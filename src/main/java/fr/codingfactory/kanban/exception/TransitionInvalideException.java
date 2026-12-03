package fr.codingfactory.kanban.exception;

import fr.codingfactory.kanban.model.Statut;

public class TransitionInvalideException extends KanbanException {
    public TransitionInvalideException(Statut depuis, Statut vers) {
        super("Transition interdite : " + depuis + " -> " + vers);
    }
}
