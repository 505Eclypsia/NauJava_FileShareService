package ru.Vlad.NauJava.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import ru.Vlad.NauJava.entity.User;

import java.util.Optional;

/**
 * Репозиторий управления учётными записями пользователей.
 */
@RepositoryRestResource(path = "users")
public interface UserRepository extends CrudRepository<User, Long> {

    /**
     * Ищет пользователя по логину.
     *
     * @param userName логин пользователя
     * @return {@link Optional} с пользователем
     */
    Optional<User> findByUsername(String userName);

}
