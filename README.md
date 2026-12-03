# KanbanBoard

Spring Boot 4.1 / Java 17 / Spring Data JPA (Hibernate) / base H2 dans un fichier.
Les données sont enregistrées dans `data/kanban.mv.db` : elles survivent aux redémarrages.

## Architecture

    config/       DemoKanban (initialisation et démonstration), MenuConsole
    service/      TacheService, UtilisateurService, ProjetService, Statistiques
    repository/   TacheRepository, UtilisateurRepository, ProjetRepository, CommentaireRepository
                  ChangementStatutRepository (interfaces Spring Data JPA)
    model/        entités Tache, Utilisateur, Projet, Commentaire, ChangementStatut
                  enums Statut, Priorite
    exception/    exceptions métier

## Lancer

    mvn spring-boot:run      (ou ▶ sur KanbanApplication dans IntelliJ)

- 1er lancement sur une base vide : création de deux utilisateurs, d'un projet et de trois tâches,
  puis démonstration des fonctionnalités. Les tâches temporaires sont supprimées après les essais.
- Lancements suivants : affichage des données enregistrées, sans changement automatique de statut
  ni ajout de données de démonstration. Un tableau sans tâche et des utilisateurs existants est accepté.
- Le menu propose lister, créer, faire avancer, rechercher et trier/paginer les tâches.
- `0` ou la fin de saisie (`Ctrl+D` sous Linux) ferme l'application et la connexion à la base.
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
    CHANGEMENT_STATUT (id PK, ancien_statut NOT NULL, nouveau_statut NOT NULL,
                       date_changement NOT NULL, tache_id FK -> TACHE)

    UTILISATEUR 1 ──< TACHE >── 1 PROJET
                        │
                        ├──< TACHE_ETIQUETTES
                        ├──< COMMENTAIRE >── 1 UTILISATEUR (auteur)
                        └──< CHANGEMENT_STATUT

## User stories couvertes

- US-1 : persistance des tâches et utilisateurs dans H2 en fichier.
- US-2 : création, modification, changement de statut, assignation et suppression des tâches.
- US-3 : création/liste des utilisateurs, validation des emails et unicité en base.
- US-4 : recherche combinée par statut, priorité, utilisateur, titre et étiquette.
- US-5 : projets et suppression en cascade de leurs tâches.
- US-6 : commentaires avec auteur et date, supprimés avec leur tâche.
- US-7 : menu console avec affichage des erreurs de saisie et des erreurs métier.
- US-8 : historique horodaté des changements de statut, sans doublon si le statut ne change pas.
- US-9 : charge par personne et tâches en retard calculées en JPQL.
- US-10 : limite WIP configurable avec `kanban.wip.limite-par-personne` (3 par défaut).
- US-11 : tri par `id`, `titre` ou `echeance`, croissant/décroissant, et pagination via l'option 5.
- US-12 : 
- US-13 : tests automatiques des repositories avec `@DataJpaTest` sur une base H2 en mémoire.

## Choix de conception

Les services accèdent aux repositories ; les entités portent les validations et règles de transition.
Les enums sont stockés sous forme de chaînes. Les suppressions projet → tâches → commentaires et
historique utilisent les cascades JPA. Les modifications de statut et d'assignation sont transactionnelles.
Les emails sont normalisés avant la vérification d'unicité. Les statistiques distinguent les utilisateurs
par identifiant, même lorsque leurs noms sont identiques.

La pagination est exécutée par la base avec `Sort` et `PageRequest`, avec l'identifiant comme second
critère pour départager les titres ou échéances identiques. Les numéros de page du menu commencent à 1.

## Vérifications automatiques

Pour lancer tous les tests :

    mvn test

Ou depuis IntelliJ : Maven → Lifecycle → test.

Les tests couvrent les validations du modèle, les services,
le menu console, les cascades, l'historique et le WIP.

L'US-13 ajoute la classe `TacheRepositoryTest` avec
9 tests utilisant `@DataJpaTest` :

- Recherche par statut.
- Recherche par priorité.
- Recherche par utilisateur.
- Recherche par titre insensible à la casse.
- Recherche par étiquette.
- Recherche multicritère.
- Recherche sans critère et sans doublon.
- Recherche sans résultat.
- Comptage par statut.

Les tests utilisent une base H2 en mémoire, indépendante
des bases H2 et PostgreSQL de l'application.

## Périmètre et suivi d'équipe

Les 13 user stories du projet sont implémentées,
y compris les fonctionnalités facultatives.

L'optimisation du chargement avec `@EntityGraph`
n'a pas été réalisée.

Le profil PostgreSQL/Docker (US-12) et l'optimisation du chargement avec `@EntityGraph` ne sont pas
implémentés ; le projet utilise H2. Les tests de repositories passent par les services dans une suite
d'intégration, sans suite dédiée `@DataJpaTest`.

À renseigner par l'équipe avant le rendu : membres, rôles PO/SM par jour, lien ou capture du tableau
Kanban, rétrospective, et validation des pull requests et du tag `v1.0`.
