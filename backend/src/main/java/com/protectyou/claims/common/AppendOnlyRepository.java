package com.protectyou.claims.common;

import java.util.Optional;

import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

/**
 * Base for insert-and-read-only tables (claim_event, payment, reserve).
 * <p>
 * Extends the bare {@link Repository} marker instead of CrudRepository/JpaRepository,
 * so no update or delete methods exist. {@link #save} is meant for new entities only;
 * the entities are also {@code @Immutable} with no setters, so an existing row
 * can never be changed through JPA.
 */
@NoRepositoryBean
public interface AppendOnlyRepository<T, ID> extends Repository<T, ID> {

    /** Inserts a new entity. */
    <S extends T> S save(S entity);

    Optional<T> findById(ID id);
}
