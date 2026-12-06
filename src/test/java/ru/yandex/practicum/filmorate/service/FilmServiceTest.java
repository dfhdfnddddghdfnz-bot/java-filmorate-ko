package ru.yandex.practicum.filmorate.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.repository.FilmRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FilmServiceTest {

    private static final Long FILM_ID = 1L;
    private static final Long USER_ID = 2L;
    private static final Long UNKNOWN_ID = 999L;

    @Mock
    private FilmRepository inMemoryFilmRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private FilmService filmService;

    @Test
    void getById_existingFilm_returnsFilm() {
        when(inMemoryFilmRepository.findById(FILM_ID)).thenReturn(Optional.of(film(FILM_ID, "Film name")));

        Film found = filmService.getById(FILM_ID);

        assertAll(
                () -> assertEquals(FILM_ID, found.getId()),
                () -> assertEquals("Film name", found.getName()));
    }

    @Test
    void getById_unknownFilm_throwsNotFoundException() {
        when(inMemoryFilmRepository.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

        assertAll(
                () -> assertEquals("Film with id=999 not found",
                        assertThrows(NotFoundException.class, () -> filmService.getById(UNKNOWN_ID)).getMessage()),
                () -> verify(inMemoryFilmRepository).findById(UNKNOWN_ID));
    }

    @Test
    void findPopular_count_returnsRepositoryResultForThatCount() {
        List<Film> popular = List.of(film(FILM_ID, "Popular"));
        when(inMemoryFilmRepository.findPopular(5)).thenReturn(popular);

        List<Film> found = filmService.findPopular(5);

        assertAll(
                () -> assertSame(popular, found),
                () -> verify(inMemoryFilmRepository).findPopular(5));
    }

    @Test
    void create_newFilm_returnsCreatedFilm() {
        Film film = film(null, "New");
        when(inMemoryFilmRepository.create(film)).thenReturn(film(FILM_ID, "New"));

        Film created = filmService.create(film);

        assertAll(
                () -> assertEquals(FILM_ID, created.getId()),
                () -> assertEquals("New", created.getName()));
    }

    @Test
    void update_existingFilm_returnsUpdatedFilm() {
        Film film = film(FILM_ID, "Updated");
        when(inMemoryFilmRepository.update(film)).thenReturn(Optional.of(film));

        Film updated = filmService.update(film);

        assertAll(
                () -> assertEquals(FILM_ID, updated.getId()),
                () -> assertEquals("Updated", updated.getName()));
    }

    @Test
    void update_unknownFilm_throwsNotFoundException() {
        Film film = film(UNKNOWN_ID, "Unknown");
        when(inMemoryFilmRepository.update(film)).thenReturn(Optional.empty());

        assertAll(
                () -> assertEquals("Film with id=999 not found",
                        assertThrows(NotFoundException.class, () -> filmService.update(film)).getMessage()),
                () -> verify(inMemoryFilmRepository).update(film));
    }

    @Test
    void addLike_existingFilmAndUser_addsLike() {
        when(inMemoryFilmRepository.addLike(FILM_ID, USER_ID)).thenReturn(true);

        filmService.addLike(FILM_ID, USER_ID);

        assertAll(
                () -> verify(userService).requireExists(USER_ID),
                () -> verify(inMemoryFilmRepository).addLike(FILM_ID, USER_ID));
    }

    @Test
    void addLike_unknownFilm_throwsNotFoundException() {
        when(inMemoryFilmRepository.addLike(UNKNOWN_ID, USER_ID)).thenReturn(false);

        assertAll(
                () -> assertEquals("Film with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> filmService.addLike(UNKNOWN_ID, USER_ID)).getMessage()),
                () -> verify(userService).requireExists(USER_ID));
    }

    @Test
    void addLike_unknownUser_throwsNotFoundExceptionWithoutTouchingFilms() {
        doThrow(new NotFoundException("User with id=999 not found")).when(userService).requireExists(UNKNOWN_ID);

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> filmService.addLike(FILM_ID, UNKNOWN_ID)).getMessage()),
                () -> verifyNoInteractions(inMemoryFilmRepository));
    }

    @Test
    void removeLike_existingFilmAndUser_removesLike() {
        when(inMemoryFilmRepository.removeLike(FILM_ID, USER_ID)).thenReturn(true);

        filmService.removeLike(FILM_ID, USER_ID);

        assertAll(
                () -> verify(userService).requireExists(USER_ID),
                () -> verify(inMemoryFilmRepository).removeLike(FILM_ID, USER_ID));
    }

    @Test
    void removeLike_unknownFilm_throwsNotFoundException() {
        when(inMemoryFilmRepository.removeLike(UNKNOWN_ID, USER_ID)).thenReturn(false);

        assertAll(
                () -> assertEquals("Film with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> filmService.removeLike(UNKNOWN_ID, USER_ID)).getMessage()),
                () -> verify(userService).requireExists(USER_ID));
    }

    @Test
    void removeLike_unknownUser_throwsNotFoundExceptionWithoutTouchingFilms() {
        doThrow(new NotFoundException("User with id=999 not found")).when(userService).requireExists(UNKNOWN_ID);

        assertAll(
                () -> assertEquals("User with id=999 not found",
                        assertThrows(NotFoundException.class,
                                () -> filmService.removeLike(FILM_ID, UNKNOWN_ID)).getMessage()),
                () -> verifyNoInteractions(inMemoryFilmRepository));
    }

    private static Film film(Long id, String name) {
        Film film = new Film();
        film.setId(id);
        film.setName(name);
        return film;
    }
}
