package ru.yandex.practicum.filmorate.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long FRIEND_ID = 2L;
    private static final Long OTHER_ID = 3L;
    private static final Long UNKNOWN_ID = 999L;

    @Mock
    private UserRepository inMemoryUserRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void create_nonBlankName_keepsName() {
        User user = user(null, "dolore", "Nick Name");
        when(inMemoryUserRepository.create(user)).thenReturn(user);

        User created = userService.create(user);

        assertAll(
                () -> assertEquals("Nick Name", created.getName()),
                () -> assertEquals("dolore", created.getLogin()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void create_blankName_usesLoginAsName(String name) {
        User user = user(null, "common", name);
        when(inMemoryUserRepository.create(user)).thenReturn(user);

        User created = userService.create(user);

        assertAll(
                () -> assertEquals("common", created.getName()),
                () -> verify(inMemoryUserRepository).create(user));
    }

    @Test
    void update_blankName_usesLoginAsName() {
        User user = user(USER_ID, "updated", "");
        when(inMemoryUserRepository.update(user)).thenReturn(Optional.of(user));

        User updated = userService.update(user);

        assertAll(
                () -> assertEquals(USER_ID, updated.getId()),
                () -> assertEquals("updated", updated.getName()));
    }

    @Test
    void update_unknownUser_throwsNotFoundException() {
        User user = user(UNKNOWN_ID, "unknown", "Unknown");
        when(inMemoryUserRepository.update(user)).thenReturn(Optional.empty());

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class, () -> userService.update(user)).getMessage()),
                () -> verify(inMemoryUserRepository).update(user));
    }

    @Test
    void getById_existingUser_returnsUser() {
        when(inMemoryUserRepository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "user", "User")));

        User found = userService.getById(USER_ID);

        assertAll(
                () -> assertEquals(USER_ID, found.getId()),
                () -> assertEquals("user", found.getLogin()));
    }

    @Test
    void getById_unknownUser_throwsNotFoundException() {
        when(inMemoryUserRepository.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class, () -> userService.getById(UNKNOWN_ID)).getMessage()),
                () -> verify(inMemoryUserRepository).findById(UNKNOWN_ID));
    }

    @Test
    void requireExists_existingUser_doesNotThrow() {
        when(inMemoryUserRepository.existsById(USER_ID)).thenReturn(true);

        assertAll(
                () -> assertDoesNotThrow(() -> userService.requireExists(USER_ID)),
                () -> verify(inMemoryUserRepository).existsById(USER_ID));
    }

    @Test
    void requireExists_unknownUser_throwsNotFoundException() {
        when(inMemoryUserRepository.existsById(UNKNOWN_ID)).thenReturn(false);

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> userService.requireExists(UNKNOWN_ID)).getMessage()),
                () -> verify(inMemoryUserRepository).existsById(UNKNOWN_ID));
    }

    @Test
    void addFriend_existingUsers_addsFriendshipInBothDirections() {
        when(inMemoryUserRepository.existsById(FRIEND_ID)).thenReturn(true);
        when(inMemoryUserRepository.addFriend(USER_ID, FRIEND_ID)).thenReturn(true);
        when(inMemoryUserRepository.addFriend(FRIEND_ID, USER_ID)).thenReturn(true);

        userService.addFriend(USER_ID, FRIEND_ID);

        assertAll(
                () -> verify(inMemoryUserRepository).addFriend(USER_ID, FRIEND_ID),
                () -> verify(inMemoryUserRepository).addFriend(FRIEND_ID, USER_ID));
    }

    @Test
    void addFriend_sameUser_throwsValidationException() {
        Long id = 1000L;
        Long sameId = 1000L;

        assertAll(
                () -> assertEquals("User with id=1000 cannot add themselves as a friend",
                        assertThrows(ValidationException.class,
                                () -> userService.addFriend(id, sameId)).getMessage()),
                () -> verifyNoInteractions(inMemoryUserRepository));
    }

    @Test
    void addFriend_unknownFriend_throwsNotFoundException() {
        when(inMemoryUserRepository.existsById(UNKNOWN_ID)).thenReturn(false);

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> userService.addFriend(USER_ID, UNKNOWN_ID)).getMessage()),
                () -> verify(inMemoryUserRepository, never()).addFriend(any(), any()));
    }

    @Test
    void addFriend_unknownUser_throwsNotFoundExceptionWithoutReverseFriendship() {
        when(inMemoryUserRepository.existsById(FRIEND_ID)).thenReturn(true);
        when(inMemoryUserRepository.addFriend(UNKNOWN_ID, FRIEND_ID)).thenReturn(false);

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> userService.addFriend(UNKNOWN_ID, FRIEND_ID)).getMessage()),
                () -> verify(inMemoryUserRepository, never()).addFriend(FRIEND_ID, UNKNOWN_ID));
    }

    @Test
    void removeFriend_existingUsers_removesFriendshipInBothDirections() {
        when(inMemoryUserRepository.existsById(FRIEND_ID)).thenReturn(true);
        when(inMemoryUserRepository.removeFriend(USER_ID, FRIEND_ID)).thenReturn(true);
        when(inMemoryUserRepository.removeFriend(FRIEND_ID, USER_ID)).thenReturn(true);

        userService.removeFriend(USER_ID, FRIEND_ID);

        assertAll(
                () -> verify(inMemoryUserRepository).removeFriend(USER_ID, FRIEND_ID),
                () -> verify(inMemoryUserRepository).removeFriend(FRIEND_ID, USER_ID));
    }

    @Test
    void removeFriend_unknownFriend_throwsNotFoundException() {
        when(inMemoryUserRepository.existsById(UNKNOWN_ID)).thenReturn(false);

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> userService.removeFriend(USER_ID, UNKNOWN_ID)).getMessage()),
                () -> verify(inMemoryUserRepository, never()).removeFriend(any(), any()));
    }

    @Test
    void removeFriend_unknownUser_throwsNotFoundExceptionWithoutReverseRemoval() {
        when(inMemoryUserRepository.existsById(FRIEND_ID)).thenReturn(true);
        when(inMemoryUserRepository.removeFriend(UNKNOWN_ID, FRIEND_ID)).thenReturn(false);

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> userService.removeFriend(UNKNOWN_ID, FRIEND_ID)).getMessage()),
                () -> verify(inMemoryUserRepository, never()).removeFriend(FRIEND_ID, UNKNOWN_ID));
    }

    @Test
    void findFriends_userWithFriends_returnsFriendsFromRepository() {
        User user = user(USER_ID, "user", "User");
        user.getFriends().addAll(Set.of(FRIEND_ID, OTHER_ID));
        when(inMemoryUserRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(inMemoryUserRepository.findAllById(Set.of(FRIEND_ID, OTHER_ID)))
                .thenReturn(List.of(user(FRIEND_ID, "friend", "Friend"), user(OTHER_ID, "other", "Other")));

        List<User> friends = userService.findFriends(USER_ID);

        assertAll(
                () -> assertEquals(List.of(FRIEND_ID, OTHER_ID), friends.stream().map(User::getId).toList()),
                () -> assertEquals(List.of("friend", "other"), friends.stream().map(User::getLogin).toList()));
    }

    @Test
    void findFriends_unknownUser_throwsNotFoundException() {
        when(inMemoryUserRepository.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class, () -> userService.findFriends(UNKNOWN_ID)).getMessage()),
                () -> verify(inMemoryUserRepository, never()).findAllById(any()));
    }

    @Test
    void findCommonFriends_usersWithSharedFriend_returnsOnlySharedFriend() {
        User user = user(USER_ID, "user", "User");
        user.getFriends().addAll(Set.of(FRIEND_ID, 4L));
        User other = user(OTHER_ID, "other", "Other");
        other.getFriends().addAll(Set.of(FRIEND_ID, 5L));
        when(inMemoryUserRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(inMemoryUserRepository.findById(OTHER_ID)).thenReturn(Optional.of(other));
        when(inMemoryUserRepository.findAllById(Set.of(FRIEND_ID)))
                .thenReturn(List.of(user(FRIEND_ID, "friend", "Friend")));

        List<User> commonFriends = userService.findCommonFriends(USER_ID, OTHER_ID);

        assertAll(
                () -> assertEquals(List.of(FRIEND_ID), commonFriends.stream().map(User::getId).toList()),
                () -> assertEquals(Set.of(FRIEND_ID, 4L), user.getFriends()));
    }

    @Test
    void findCommonFriends_unknownOtherUser_throwsNotFoundException() {
        when(inMemoryUserRepository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "user", "User")));
        when(inMemoryUserRepository.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> userService.findCommonFriends(USER_ID, UNKNOWN_ID)).getMessage()),
                () -> verify(inMemoryUserRepository, never()).findAllById(any()));
    }

    private static User user(Long id, String login, String name) {
        User user = new User();
        user.setId(id);
        user.setLogin(login);
        user.setName(name);
        return user;
    }
}
