package fr.codingfactory.kanban.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Implémentation en mémoire. Une LinkedHashMap conserve l'ordre d'insertion,
 * ce qui rend les affichages prévisibles.
 */
public class InMemoryRepository<T extends Identifiable<ID>, ID> implements Repository<T, ID> {

    private final Map<ID, T> donnees = new LinkedHashMap<>();

    @Override
    public T save(T entite) {
        Objects.requireNonNull(entite, "Entité nulle");
        ID id = entite.getId();               // possible grâce à la borne Identifiable<ID>
        if (id == null) {
            throw new IllegalArgumentException("Entité sans identifiant");
        }
        donnees.put(id, entite);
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
        return donnees.values().stream().filter(filtre).toList();  // toList() : non modifiable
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
