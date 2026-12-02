# KanbanBoard

Projet fil rouge — Programmation Avancée Java (Coding Factory by ESIEE-IT).

## Équipe
- Cyrine 
- Kenza
- Yvonne

## Lancer le projet
```bash
mvn compile
mvn exec:java -Dexec.mainClass=fr.codingfactory.kanban.App
# ou : lancer App.main depuis l'IDE
```

## TP 1 — Réponses aux questions

**Q1. Pourquoi un record pour Utilisateur mais pas pour Tache ?**

Un record est immuable, et un utilisateur ne change jamais après sa création. Une tâche, elle, change au cours de sa vie (statut, assignation, priorité, étiquettes). Elle a donc besoin de setters et de méthodes qui la modifient, ce qu'un record ne permet pas.

**Q2. Que se passerait-il dans un HashSet<Tache> si equals utilisait aussi le statut, et qu'on changeait le statut d'une tâche après l'avoir ajoutée ?**
Le hashCode de la tâche changerait après son ajout. Le HashSet la chercherait alors dans la mauvaise case : contains et remove renverraient false alors que la tâche est bien dans l'ensemble. On pourrait même l'ajouter une deuxième fois.

**Q3. Pourquoi getTaches() ne renvoie-t-il pas directement la liste interne ?**

Si on renvoyait la liste interne, le code appelant pourrait la modifier directement (getTaches().add(...), clear()…). Il contournerait ainsi les règles de ajouterTache, comme l'interdiction des doublons. Une vue non modifiable protège l'état interne du projet (encapsulation).

**Q4. Pourquoi la borne T extends Identifiable<ID> est-elle nécessaire dans InMemoryRepository ?**

Pour ranger une entité dans la Map, save a besoin de sa clé : `donnees.put(entite.getId(), entite)`. Sans la borne, T pourrait être n'importe quel type et le compilateur refuserait l'appel à `getId()` (« cannot find symbol »). La borne garantit que tout T sait donner son identifiant, et que cet identifiant est bien du type ID utilisé comme clé.

**Q5. Pourquoi Predicate<? super T> plutôt que Predicate<T> ? Exemple d'appel qui ne compilerait pas sans le joker.**

Le prédicat consomme des T (il les reçoit pour les tester) : d'après la règle PECS (Consumer Super), un prédicat écrit pour un super-type de T convient aussi. Exemple :

```java
Predicate<Object> nonNull = o -> o != null;
Repository<Tache, Long> taches = new InMemoryRepository<>();
taches.findAll(nonNull);   // OK avec Predicate<? super Tache>
                           // erreur avec Predicate<Tache> : Predicate<Object> n'est pas un Predicate<Tache>
```

Cela permet de réutiliser des prédicats génériques (sur Object, ou sur Identifiable<Long> comme `e -> e.getId() > 5`) pour toutes les entités.
