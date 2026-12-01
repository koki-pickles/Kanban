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

**Q2. Que se passerait-il dans un HashSet<Tache> si equals utilisait aussi le statut, et qu'on changeait le statut d'une tâche après l'avoir ajoutée ?**

**Q3. Pourquoi getTaches() ne renvoie-t-il pas directement la liste interne ?**

**Q4. Pourquoi la borne T extends Identifiable<ID> est-elle nécessaire dans InMemoryRepository ?**

**Q5. Pourquoi Predicate<? super T> plutôt que Predicate<T> ? Exemple d'appel qui ne compilerait pas sans le joker.**
