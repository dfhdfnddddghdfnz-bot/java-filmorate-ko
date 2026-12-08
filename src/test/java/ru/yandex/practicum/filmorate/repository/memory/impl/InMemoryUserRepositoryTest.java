package ru.yandex.practicum.filmorate.repository.memory.impl;

import org.junit.jupiter.api.Test;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryUserRepositoryTest {

    private static final Long UNKNOWN_ID = 999L;

    private final InMemoryUserRepository inMemoryUserRepository = new InMemoryUserRepository();

    @Test
    void create_twoUsers_assignsSequentialIdsStartingFromOne() {
        User first = inMemoryUserRepository.create(user("first"));
        User second = inMemoryUserRepository.create(user("second"));

        assertAll(
                () -> assertEquals(1L, first.getId()),
                () -> assertEquals(2L, second.getId()),
                () -> assertEquals(List.of("first", "second"), storedLogins()));
    }

    @Test
    void findById_storedAndUnknownIds_returnsOnlyStoredUser() {
        User stored = inMemoryUserRepository.create(user("stored"));
        Long storedId = stored.getId();

        assertAll(
                () -> assertEquals(Optional.of(stored), inMemoryUserRepository.findById(storedId)),
                () -> assertEquals(Optional.empty(), inMemoryUserRepository.findById(UNKNOWN_ID)));
    }

    @Test
    void existsById_storedAndUnknownIds_reportsOnlyStoredUser() {
        Long storedId = inMemoryUserRepository.create(user("stored")).getId();

        assertAll(
                () -> assertTrue(inMemoryUserRepository.existsById(storedId)),
                () -> assertFalse(inMemoryUserRepository.existsById(UNKNOWN_ID)));
    }

    @Test
    void findAllById_unorderedIdsWithUnknownId_returnsStoredUsersOrderedById() {
        User first = inMemoryUserRepository.create(user("first"));
        inMemoryUserRepository.create(user("second"));
        User third = inMemoryUserRepository.create(user("third"));

        List<User> found = inMemoryUserRepository.findAllById(List.of(third.getId(), UNKNOWN_ID, first.getId()));

        assertAll(
                () -> assertEquals(List.of(first.getId(), third.getId()), found.stream().map(User::getId).toList()),
                () -> assertEquals(List.of("first", "third"), found.stream().map(User::getLogin).toList()));
    }

    @Test
    void update_userWithFriends_replacesUserKeepingFriends() {
        User created = inMemoryUserRepository.create(user("original"));
        User friend = inMemoryUserRepository.create(user("friend"));
        inMemoryUserRepository.addFriend(created.getId(), friend.getId());
        User changes = user("updated");
        changes.setId(created.getId());

        Optional<User> updated = inMemoryUserRepository.update(changes);

        assertAll(
                () -> assertEquals(Optional.of(changes), updated),
                () -> assertEquals(List.of("updated", "friend"), storedLogins()),
                () -> assertEquals(Set.of(friend.getId()), changes.getFriends()));
    }

    @Test
    void update_unknownId_returnsEmptyAndKeepsStoredUsers() {
        inMemoryUserRepository.create(user("existing"));
        User unknown = user("unknown");
        unknown.setId(UNKNOWN_ID);

        Optional<User> updated = inMemoryUserRepository.update(unknown);

        assertAll(
                () -> assertEquals(Optional.empty(), updated),
                () -> assertEquals(List.of("existing"), storedLogins()));
    }

    @Test
    void addFriend_existingUser_addsFriendOneWayOnly() {
        User user = inMemoryUserRepository.create(user("user"));
        User friend = inMemoryUserRepository.create(user("friend"));

        Boolean added = inMemoryUserRepository.addFriend(user.getId(), friend.getId());

        assertAll(
                () -> assertTrue(added),
                () -> assertEquals(Set.of(friend.getId()), user.getFriends()),
                () -> assertEquals(Set.of(), friend.getFriends()));
    }

    @Test
    void addFriend_unknownUser_returnsFalse() {
        User friend = inMemoryUserRepository.create(user("friend"));

        Boolean added = inMemoryUserRepository.addFriend(UNKNOWN_ID, friend.getId());

        assertAll(
                () -> assertFalse(added),
                () -> assertEquals(List.of("friend"), storedLogins()));
    }

    @Test
    void removeFriend_friend_removesOnlyThatFriendOneWay() {
        User user = inMemoryUserRepository.create(user("user"));
        User friend = inMemoryUserRepository.create(user("friend"));
        User other = inMemoryUserRepository.create(user("other"));
        inMemoryUserRepository.addFriend(user.getId(), friend.getId());
        inMemoryUserRepository.addFriend(user.getId(), other.getId());
        inMemoryUserRepository.addFriend(friend.getId(), user.getId());

        Boolean removed = inMemoryUserRepository.removeFriend(user.getId(), friend.getId());

        assertAll(
                () -> assertTrue(removed),
                () -> assertEquals(Set.of(other.getId()), user.getFriends()),
                () -> assertEquals(Set.of(user.getId()), friend.getFriends()));
    }

    @Test
    void removeFriend_notFriend_returnsTrueAndKeepsFriendsEmpty() {
        User user = inMemoryUserRepository.create(user("user"));
        User stranger = inMemoryUserRepository.create(user("stranger"));

        Boolean removed = inMemoryUserRepository.removeFriend(user.getId(), stranger.getId());

        assertAll(
                () -> assertTrue(removed),
                () -> assertEquals(Set.of(), user.getFriends()));
    }

    @Test
    void removeFriend_unknownUser_returnsFalse() {
        User friend = inMemoryUserRepository.create(user("friend"));

        Boolean removed = inMemoryUserRepository.removeFriend(UNKNOWN_ID, friend.getId());

        assertAll(
                () -> assertFalse(removed),
                () -> assertEquals(List.of("friend"), storedLogins()));
    }

    private List<String> storedLogins() {
        return inMemoryUserRepository.findAll().stream()
                .map(User::getLogin)
                .toList();
    }

    private static User user(String login) {
        User user = new User();
        user.setEmail(login + "@mail.ru");
        user.setLogin(login);
        user.setName(login);
        user.setBirthday(LocalDate.of(1946, 8, 20));
        return user;
    }
}
