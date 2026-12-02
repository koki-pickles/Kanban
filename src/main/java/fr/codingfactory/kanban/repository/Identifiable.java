package fr.codingfactory.kanban.repository;

/** Tout objet stocké dans un repository sait donner son identifiant. */
public interface Identifiable<ID> {
    ID getId();
}
