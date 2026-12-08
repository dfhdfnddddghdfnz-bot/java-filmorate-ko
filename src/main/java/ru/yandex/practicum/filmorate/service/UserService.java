package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.repository.UserRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository inMemoryUserRepository;

    public List<User> findAll() {
        return inMemoryUserRepository.findAll();
    }

    public User getById(Long id) {
        return inMemoryUserRepository.findById(id)
                .orElseThrow(() -> userNotFound(id));
    }

    public void requireExists(Long id) {
        requireFound(inMemoryUserRepository.existsById(id), id);
    }

    public User create(User user) {
        useLoginAsNameIfBlank(user);
        User created = inMemoryUserRepository.create(user);
        log.info("User created: id={}, login='{}'", created.getId(), created.getLogin());
        return created;
    }

    public User update(User user) {
        useLoginAsNameIfBlank(user);
        User updated = inMemoryUserRepository.update(user)
                .orElseThrow(() -> userNotFound(user.getId()));
        log.info("User updated: id={}, login='{}'", updated.getId(), updated.getLogin());
        return updated;
    }

    public void addFriend(Long id, Long friendId) {
        if (id.equals(friendId)) {
            throw new ValidationException("User with id=%d cannot add themselves as a friend".formatted(id));
        }
        requireExists(friendId);
        requireFound(inMemoryUserRepository.addFriend(id, friendId), id);
        inMemoryUserRepository.addFriend(friendId, id);
        log.info("Friendship added: id={}, friendId={}", id, friendId);
    }

    public void removeFriend(Long id, Long friendId) {
        requireExists(friendId);
        requireFound(inMemoryUserRepository.removeFriend(id, friendId), id);
        inMemoryUserRepository.removeFriend(friendId, id);
        log.info("Friendship removed: id={}, friendId={}", id, friendId);
    }

    public List<User> findFriends(Long id) {
        List<User> friends = inMemoryUserRepository.findAllById(getById(id).getFriends());
        log.debug("Found {} friends of user id={}", friends.size(), id);
        return friends;
    }

    public List<User> findCommonFriends(Long id, Long otherId) {
        Set<Long> commonIds = new HashSet<>(getById(id).getFriends());
        commonIds.retainAll(getById(otherId).getFriends());
        List<User> commonFriends = inMemoryUserRepository.findAllById(commonIds);
        log.debug("Found {} common friends of users id={} and id={}", commonFriends.size(), id, otherId);
        return commonFriends;
    }

    private static void requireFound(Boolean found, Long id) {
        if (!Boolean.TRUE.equals(found)) {
            throw userNotFound(id);
        }
    }

    private static NotFoundException userNotFound(Long id) {
        return new NotFoundException("User with id=%d not found".formatted(id));
    }

    private static void useLoginAsNameIfBlank(User user) {
        if (!StringUtils.hasText(user.getName())) {
            user.setName(user.getLogin());
        }
    }
}
