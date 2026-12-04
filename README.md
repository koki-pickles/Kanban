# KanbanBoard

Spring Boot 4.1 / Java 17 / Spring Data JPA (Hibernate) / base H2 dans un fichier.
Les données sont enregistrées dans `data/kanban.mv.db` : elles survivent aux redémarrages.

## Équipe

Membres : Cyrine, Kenza, Yvonne.

| Jour     | Product Owner | Scrum Master  |
|----------|---------------|---------------|
| Mercredi | —             | —             |
| Jeudi    | Yvonne        | Cyrine        |
| Vendredi | Kenza         | Yvonne        |


Tableau Kanban (GitHub Projects) en fin de sprint 3 :
https://github.com/users/koki-pickles/projects/2/views/1

![Tableau Kanban en fin de sprint 3](docs/tableau-kanban.png)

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
- Le menu propose lister, créer, faire avancer, rechercher, trier/paginer et assigner les tâches.
- `0` ou la fin de saisie (`Ctrl+D` sous Linux) ferme l'application et la connexion à la base.
- Repartir d'une base neuve : arrêter l'application et supprimer le dossier `data/`.

### Avec PostgreSQL (US-12)

Le profil `postgres` remplace H2 par une base PostgreSQL 16 lancée avec Docker
(port 5433, base, utilisateur et mot de passe `kanban`) :

    docker compose up -d
    mvn spring-boot:run -Dspring-boot.run.profiles=postgres

Les données sont conservées dans le volume Docker `kanban_postgres_data`.
La console H2 est désactivée avec ce profil. Arrêter la base : `docker compose down`.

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
- US-12 : profil `postgres` pour utiliser PostgreSQL avec Docker à la place de H2.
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

Le bonus ajoute `TacheRepositoryN1Test` (3 tests) qui compte les requêtes SQL (voir ci-dessous).

## Bonus : suppression du N + 1 avec @EntityGraph

Problème : `Tache` a 3 relations chargées en EAGER (`etiquettes`, `assigne`, `projet`).
EAGER veut dire « tout de suite », pas « dans la même requête » : Hibernate lit d'abord
les tâches, puis lance une requête par tâche pour les étiquettes, et une par
utilisateur / projet différent.

Correction : `@EntityGraph(attributePaths = {"etiquettes", "assigne", "projet"})`
sur `findAll()`, `findAll(Pageable)` et `rechercher(...)` dans `TacheRepository`.
Les relations arrivent dans la même requête (left join).

Mesure (10 tâches, 3 utilisateurs, 2 projets), via les statistiques Hibernate :

| Méthode                      | Avant | Après |
|------------------------------|------:|------:|
| `findAll()` / `lister()`     |    16 |     1 |
| `rechercher(...)`            |    16 |     1 |
| `findAll(page 0, taille 4)`  |    11 |     2 |

Preuve automatique : `TacheRepositoryN1Test` (`mvn test -Dtest=TacheRepositoryN1Test`).
La pagination reste faite par la base : Hibernate pagine les tâches dans une sous-requête,
puis joint les étiquettes.

## Ce qui n'a pas été fait, et pourquoi

- Les relations restent en EAGER plutôt qu'en LAZY : `Statistiques` et `DemoKanban` lisent les
  étiquettes et l'utilisateur assigné en dehors d'une transaction, ce qui provoquerait une
  `LazyInitializationException`. Le N + 1 est corrigé avec `@EntityGraph` à la place.
- `findByStatut`, `findByAssigneId` et `findByProjetId` n'ont pas reçu `@EntityGraph` :
  ces listes sont plus courtes et le temps a été donné aux user stories. Il suffirait
  d'ajouter la même annotation.
- Avec le profil `postgres`, la console H2 n'est pas disponible : on consulte la base avec
  un client PostgreSQL (par exemple `docker exec -it kanban-postgres psql -U kanban`).
