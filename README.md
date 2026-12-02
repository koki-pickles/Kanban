# kanban-jpa — projet de départ du TP 2 (persistance JPA)

Spring Boot 4.1 / Java 17. Ce projet contient le code du jour 1 (model,
repository, exception, Statistiques), organisé en couches Spring :

    config/       KanbanConfig (beans des repositories en mémoire), DemoKanban (scénario)
    service/      TacheService, UtilisateurService, Statistiques
    repository/   Repository<T,ID>, InMemoryRepository, Identifiable   ← à remplacer par JPA
    model/        Tache, Utilisateur, Projet, Statut, Priorite
    exception/    exceptions métier

## Lancer
    mvn spring-boot:run      (ou ▶ sur KanbanApplication dans IntelliJ)

Le scénario de DemoKanban s'affiche dans la console. Les données sont EN MÉMOIRE :
à chaque lancement, on repart de zéro (« Au démarrage : 0 tâche(s) »).
Objectif du TP 2 : qu'au deuxième lancement, les tâches soient toujours là.
