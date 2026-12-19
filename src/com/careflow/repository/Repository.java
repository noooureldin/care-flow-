package com.careflow.repository;

import com.careflow.util.Messages;
import com.careflow.model.Identifiable;
import com.careflow.util.Result;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Collection-like access to stored entities. Services depend on this
 * abstraction, never on how or where the entities are stored.
 */
public interface Repository<T extends Identifiable> {

    Optional<T> findById(String id);

    /** The entity, or a failure saying "The <noun> does not exist" so services do not repeat that check. */
    default boolean exists(String id) {
        return findById(id).isPresent();
    }

    default Result<T> require(String id, String noun) {
        return findById(id).map(Result::ok).orElseGet(() -> Result.fail(Messages.get("repository.the-does-not-exist", noun)));
    }

    List<T> findAll();

    List<T> find(Predicate<? super T> filter);

    /** Inserts a new entity or replaces the one with the same id. */
    void save(T entity);

    String nextId();

    int count();
}
