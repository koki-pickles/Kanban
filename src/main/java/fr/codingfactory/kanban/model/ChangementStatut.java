package fr.codingfactory.kanban.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class ChangementStatut {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tache_id", nullable = false)
    private Tache tache;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut ancienStatut;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut nouveauStatut;

    @Column(name = "date_changement", nullable = false)
    private LocalDateTime date;

    protected ChangementStatut() {
    }

    public ChangementStatut(Tache tache,
                            Statut ancienStatut,
                            Statut nouveauStatut) {
        this.tache = tache;
        this.ancienStatut = ancienStatut;
        this.nouveauStatut = nouveauStatut;
        this.date = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Tache getTache() {
        return tache;
    }

    public Statut getAncienStatut() {
        return ancienStatut;
    }

    public Statut getNouveauStatut() {
        return nouveauStatut;
    }

    public LocalDateTime getDate() {
        return date;
    }

    @Override
    public String toString() {
        return ancienStatut + " -> " + nouveauStatut
                + " | Date : " + date;
    }
}