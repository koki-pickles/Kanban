package fr.codingfactory.kanban.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public class InMemoryRepository<T extends Identifiable<ID>, ID> implements Repository<T, ID> {

    // LinkedHashMap : conserve l'ordre d'insertion
    private final Map<ID, T> donnees = new LinkedHashMap<>();

    @Override
    public T save(T entite) {
        if (entite == null || entite.getId() == null) {
            throw new IllegalArgumentException("Impossible d'enregistrer une entité null ou sans identifiant");
        }
        donnees.put(entite.getId(), entite);   // ajoute ou remplace
        return entite;
    }

    @Override
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public List<T> findAll() {
        return List.copyOf(donnees.values());  // copie non modifiable
    }

    @Override
    public List<T> findAll(Predicate<? super T> filtre) {
        return donnees.values().stream().filter(filtre).toList();
    }

    @Override
    public boolean deleteById(ID id) {
        return donnees.remove(id) != null;
    }

    @Override
    public long count() {
        return donnees.size();
    }
}
