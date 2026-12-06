package ru.yandex.practicum.filmorate.repository.memory.impl;

import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.repository.UserRepository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryUserRepository implements UserRepository {

    private final Map<Long, User> users = new ConcurrentSkipListMap<>();
    private final AtomicLong idSequence = new AtomicLong();

    @Override
    public List<User> findAll() {
        return List.copyOf(users.values());
    }

    @Override
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public List<User> findAllById(Collection<Long> ids) {
        return ids.stream()
                .sorted()
                .map(users::get)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public Boolean existsById(Long id) {
        return users.containsKey(id);
    }

    @Override
    public User create(User user) {
        user.setId(idSequence.incrementAndGet());
        users.put(user.getId(), user);
        return user;
    }

    @Override
    public Optional<User> update(User user) {
        return Optional.ofNullable(users.computeIfPresent(user.getId(), (id, stored) -> {
            user.setFriends(stored.getFriends());
            return user;
        }));
    }

    @Override
    public Boolean addFriend(Long userId, Long friendId) {
        User user = users.get(userId);
        if (user == null) {
            return false;
        }
        user.getFriends().add(friendId);
        return true;
    }

    @Override
    public Boolean removeFriend(Long userId, Long friendId) {
        User user = users.get(userId);
        if (user == null) {
            return false;
        }
        user.getFriends().remove(friendId);
        return true;
    }
}
