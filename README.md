# KanbanBoard — Sprint 1 : persistance JPA

Spring Boot 4.1 / Java 17 / Spring Data JPA (Hibernate) / base H2 dans un fichier.
Les données sont enregistrées dans `data/kanban.mv.db` : elles survivent aux redémarrages.

## Architecture

    config/       DemoKanban (scénario de démonstration, lancé au démarrage)
    service/      TacheService, UtilisateurService, ProjetService, Statistiques
    repository/   TacheRepository, UtilisateurRepository, ProjetRepository, CommentaireRepository
                  (interfaces Spring Data JPA : aucune implémentation à écrire)
    model/        entités Tache, Utilisateur, Projet, Commentaire ; enums Statut, Priorite
    exception/    exceptions métier

## Lancer

    mvn spring-boot:run      (ou ▶ sur KanbanApplication dans IntelliJ)

- 1er lancement (base vide) : « Au démarrage : 0 tâche(s) », création des données de démo.
- Lancements suivants : « Au démarrage : 3 tâche(s) » : les données ont survécu.
- Repartir d'une base neuve : arrêter l'application et supprimer le dossier `data/`.

## Console H2

Pendant que l'application tourne : http://localhost:8080/h2-console

| Champ     | Valeur                       |
|-----------|------------------------------|
| JDBC URL  | `jdbc:h2:file:./data/kanban` |
| User Name | `sa`                         |
| Password  | (vide)                       |

Requêtes utiles : `SELECT * FROM TACHE`, `SELECT * FROM TACHE_ETIQUETTES`, `SELECT * FROM UTILISATEUR`.

## Schéma des tables

    UTILISATEUR (id PK, nom NOT NULL, email NOT NULL UNIQUE)
    PROJET      (id PK, nom NOT NULL)
    TACHE       (id PK, titre NOT NULL, description, statut NOT NULL, priorite NOT NULL,
                 echeance, assigne_id FK -> UTILISATEUR, projet_id FK -> PROJET)
    TACHE_ETIQUETTES (tache_id FK -> TACHE, etiquette)
    COMMENTAIRE (id PK, texte NOT NULL, date_commentaire NOT NULL,
                 auteur_id FK -> UTILISATEUR, tache_id FK -> TACHE)

    UTILISATEUR 1 ──< TACHE >── 1 PROJET
                        │
                        ├──< TACHE_ETIQUETTES
                        └──< COMMENTAIRE >── 1 UTILISATEUR (auteur)

## User stories couvertes

- US-1 persistance, US-2 gestion des tâches, US-4 recherche (méthodes dérivées + JPQL)
- Bonus : US-5 projets (`@OneToMany`, cascade), US-6 commentaires
