package fr.codingfactory.kanban.model;

/** Les colonnes du tableau Kanban, dans l'ordre du flux de travail. */
public enum Statut {
    A_FAIRE("À faire"),
    EN_COURS("En cours"),
    EN_REVUE("En revue"),
    TERMINEE("Terminée");

    private final String libelle;

    Statut(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
