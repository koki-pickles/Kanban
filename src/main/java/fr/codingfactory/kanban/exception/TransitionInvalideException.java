package fr.codingfactory.kanban.exception;

import fr.codingfactory.kanban.model.Statut;

public class TransitionInvalideException extends KanbanException {

    public TransitionInvalideException(Statut depart, Statut arrivee) {
        super("Transition interdite : " + depart + " -> " + arrivee);
    }
}
