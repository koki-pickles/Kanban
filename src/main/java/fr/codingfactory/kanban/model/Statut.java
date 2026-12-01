package fr.codingfactory.kanban.model;

public class Statut {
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
