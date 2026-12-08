package ru.yandex.practicum.filmorate.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.service.UserService;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @Test
    void findAll_existingUsers_returnsAllUsers() throws Exception {
        User user = validUser();
        user.setId(1L);
        when(userService.findAll()).thenReturn(List.of(user));

        mockMvc.perform(get("/users"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(1),
                        jsonPath("$[0].login").value("dolore"));
    }

    @Test
    void create_validUser_returnsCreatedUser() throws Exception {
        when(userService.create(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(json(validUser())))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(1),
                        jsonPath("$.email").value("mail@mail.ru"),
                        jsonPath("$.login").value("dolore"),
                        jsonPath("$.name").value("Nick Name"),
                        jsonPath("$.birthday").value("1946-08-20"));
    }

    @Test
    void create_emptyBody_returnsBadRequestProblem() throws Exception {
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.instance").value("/users"));
    }

    @Test
    void create_invalidUser_returnsFieldViolations() throws Exception {
        User user = validUser();
        user.setEmail("this-is-invalid?email@");
        user.setLogin("dolore ullamco");
        user.setBirthday(LocalDate.of(2446, 8, 20));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(json(user)))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.errors[*].field", containsInAnyOrder("email", "login", "birthday")),
                        jsonPath("$.errors[*].message", containsInAnyOrder(
                                "must be a well-formed email address",
                                "must not contain whitespace",
                                "must not be in the future")));
    }

    @Test
    void update_missingId_returnsIdViolation() throws Exception {
        mockMvc.perform(put("/users").contentType(MediaType.APPLICATION_JSON).content(json(validUser())))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.errors.length()").value(1),
                        jsonPath("$.errors[0].field").value("id"),
                        jsonPath("$.errors[0].message").value("must not be null"));
    }

    @Test
    void update_unknownUser_returnsNotFoundProblem() throws Exception {
        User user = validUser();
        user.setId(999L);
        when(userService.update(any(User.class))).thenThrow(new NotFoundException("User with id=999 not found"));

        mockMvc.perform(put("/users").contentType(MediaType.APPLICATION_JSON).content(json(user)))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("User with id=999 not found"));
    }

    @Test
    void create_bodyWithFriends_ignoresFriends() throws Exception {
        User user = validUser();
        user.getFriends().add(5L);
        when(userService.create(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(json(user)))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.login").value("dolore"),
                        jsonPath("$.friends").isEmpty());
    }

    @Test
    void getById_existingUser_returnsUserWithFriends() throws Exception {
        User user = validUser();
        user.setId(1L);
        user.getFriends().add(2L);
        when(userService.getById(1L)).thenReturn(user);

        mockMvc.perform(get("/users/1"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(1),
                        jsonPath("$.login").value("dolore"),
                        jsonPath("$.friends[0]").value(2));
    }

    @Test
    void getById_unknownUser_returnsNotFoundProblem() throws Exception {
        when(userService.getById(999L)).thenThrow(new NotFoundException("User with id=999 not found"));

        mockMvc.perform(get("/users/999"))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.detail").value("User with id=999 not found"));
    }

    @Test
    void getById_nonNumericId_returnsBadRequestProblem() throws Exception {
        mockMvc.perform(get("/users/abc"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400));
    }

    @Test
    void addFriend_existingUsers_returnsNoContent() throws Exception {
        mockMvc.perform(put("/users/1/friends/2"))
                .andExpectAll(
                        status().isNoContent(),
                        content().string(""),
                        result -> verify(userService).addFriend(1L, 2L));
    }

    @Test
    void addFriend_sameUser_returnsBadRequestProblem() throws Exception {
        doThrow(new ValidationException("User with id=1 cannot add themselves as a friend"))
                .when(userService).addFriend(1L, 1L);

        mockMvc.perform(put("/users/1/friends/1"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.detail").value("User with id=1 cannot add themselves as a friend"));
    }

    @Test
    void removeFriend_existingUsers_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/users/1/friends/2"))
                .andExpectAll(
                        status().isNoContent(),
                        content().string(""),
                        result -> verify(userService).removeFriend(1L, 2L));
    }

    @Test
    void removeFriend_unknownFriend_returnsNotFoundProblem() throws Exception {
        doThrow(new NotFoundException("User with id=999 not found")).when(userService).removeFriend(1L, 999L);

        mockMvc.perform(delete("/users/1/friends/999"))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentType(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.detail").value("User with id=999 not found"));
    }

    @Test
    void findFriends_existingUser_returnsFriends() throws Exception {
        User friend = validUser();
        friend.setId(2L);
        when(userService.findFriends(1L)).thenReturn(List.of(friend));

        mockMvc.perform(get("/users/1/friends"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(2));
    }

    @Test
    void findCommonFriends_existingUsers_returnsCommonFriends() throws Exception {
        User common = validUser();
        common.setId(3L);
        when(userService.findCommonFriends(1L, 2L)).thenReturn(List.of(common));

        mockMvc.perform(get("/users/1/friends/common/2"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(3));
    }

    private String json(User user) throws Exception {
        return objectMapper.writeValueAsString(user);
    }

    private static User validUser() {
        User user = new User();
        user.setEmail("mail@mail.ru");
        user.setLogin("dolore");
        user.setName("Nick Name");
        user.setBirthday(LocalDate.of(1946, 8, 20));
        return user;
    }
}
