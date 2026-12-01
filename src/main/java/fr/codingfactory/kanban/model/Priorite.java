package fr.codingfactory.kanban.model;

public enum Priorite {
    BASSE("Basse", 1),
    MOYENNE("Moyenne", 2),
    HAUTE("Haute", 3),
    CRITIQUE("Critique", 4);

    private final String libelle;
    private final int poids;

    Priorite(String libelle, int poids) {
        this.libelle = libelle;
        this.poids = poids;
    }

    public String getLibelle() { return libelle; }
    public int getPoids() { return poids; }
}