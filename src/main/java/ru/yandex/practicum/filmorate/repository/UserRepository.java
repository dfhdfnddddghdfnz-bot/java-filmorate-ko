package ru.yandex.practicum.filmorate.repository;

import ru.yandex.practicum.filmorate.model.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository {

    List<User> findAll();

    Optional<User> findById(Long id);

    List<User> findAllById(Collection<Long> ids);

    Boolean existsById(Long id);

    User create(User user);

    Optional<User> update(User user);

    Boolean addFriend(Long userId, Long friendId);

    Boolean removeFriend(Long userId, Long friendId);
}
