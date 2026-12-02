package fr.codingfactory.kanban.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public interface Repository<T extends Identifiable<ID>, ID> {
    T save(T entity);
    Optional<T> findById(ID id);
    List<T> findAll();
    List<T> findAll(Predicate<? super T> filtre);
    boolean deleteById(ID id);
    long count();
}
