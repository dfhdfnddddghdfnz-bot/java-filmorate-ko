package ru.yandex.practicum.filmorate.repository.memory.impl;

import org.junit.jupiter.api.Test;
import ru.yandex.practicum.filmorate.model.Film;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryFilmRepositoryTest {

    private static final Long FIRST_USER_ID = 1L;
    private static final Long SECOND_USER_ID = 2L;
    private static final Long THIRD_USER_ID = 3L;
    private static final Long UNKNOWN_ID = 999L;

    private final InMemoryFilmRepository inMemoryFilmRepository = new InMemoryFilmRepository();

    @Test
    void create_twoFilms_assignsSequentialIdsStartingFromOne() {
        Film first = inMemoryFilmRepository.create(film("First"));
        Film second = inMemoryFilmRepository.create(film("Second"));

        assertAll(
                () -> assertEquals(1L, first.getId()),
                () -> assertEquals(2L, second.getId()),
                () -> assertEquals(List.of("First", "Second"), storedNames()));
    }

    @Test
    void findById_storedAndUnknownIds_returnsOnlyStoredFilm() {
        Film stored = inMemoryFilmRepository.create(film("Stored"));
        Long storedId = stored.getId();

        assertAll(
                () -> assertEquals(Optional.of(stored), inMemoryFilmRepository.findById(storedId)),
                () -> assertEquals(Optional.empty(), inMemoryFilmRepository.findById(UNKNOWN_ID)));
    }

    @Test
    void update_likedFilm_replacesFilmKeepingLikes() {
        Film created = inMemoryFilmRepository.create(film("Original"));
        inMemoryFilmRepository.addLike(created.getId(), FIRST_USER_ID);
        Film changes = film("Updated");
        changes.setId(created.getId());

        Optional<Film> updated = inMemoryFilmRepository.update(changes);

        assertAll(
                () -> assertEquals(Optional.of(changes), updated),
                () -> assertEquals(List.of("Updated"), storedNames()),
                () -> assertEquals(Set.of(FIRST_USER_ID), changes.getLikes()));
    }

    @Test
    void update_unknownId_returnsEmptyAndKeepsStoredFilms() {
        inMemoryFilmRepository.create(film("Existing"));
        Film unknown = film("Unknown");
        unknown.setId(UNKNOWN_ID);

        Optional<Film> updated = inMemoryFilmRepository.update(unknown);

        assertAll(
                () -> assertEquals(Optional.empty(), updated),
                () -> assertEquals(List.of("Existing"), storedNames()));
    }

    @Test
    void addLike_sameUserTwice_keepsSingleLikeOnThatFilmOnly() {
        Film liked = inMemoryFilmRepository.create(film("Liked"));
        Film other = inMemoryFilmRepository.create(film("Other"));

        Boolean firstAdded = inMemoryFilmRepository.addLike(liked.getId(), FIRST_USER_ID);
        Boolean secondAdded = inMemoryFilmRepository.addLike(liked.getId(), FIRST_USER_ID);

        assertAll(
                () -> assertTrue(firstAdded),
                () -> assertTrue(secondAdded),
                () -> assertEquals(Set.of(FIRST_USER_ID), liked.getLikes()),
                () -> assertEquals(Set.of(), other.getLikes()));
    }

    @Test
    void addLike_unknownFilm_returnsFalse() {
        Film existing = inMemoryFilmRepository.create(film("Existing"));

        Boolean added = inMemoryFilmRepository.addLike(UNKNOWN_ID, FIRST_USER_ID);

        assertAll(
                () -> assertFalse(added),
                () -> assertEquals(Set.of(), existing.getLikes()));
    }

    @Test
    void removeLike_likedFilm_removesOnlyThatUsersLike() {
        Film film = inMemoryFilmRepository.create(film("Liked"));
        inMemoryFilmRepository.addLike(film.getId(), FIRST_USER_ID);
        inMemoryFilmRepository.addLike(film.getId(), SECOND_USER_ID);

        Boolean removed = inMemoryFilmRepository.removeLike(film.getId(), FIRST_USER_ID);
        Boolean removedAgain = inMemoryFilmRepository.removeLike(film.getId(), FIRST_USER_ID);

        assertAll(
                () -> assertTrue(removed),
                () -> assertTrue(removedAgain),
                () -> assertEquals(Set.of(SECOND_USER_ID), film.getLikes()));
    }

    @Test
    void removeLike_unknownFilm_returnsFalse() {
        Film film = inMemoryFilmRepository.create(film("Liked"));
        inMemoryFilmRepository.addLike(film.getId(), FIRST_USER_ID);

        Boolean removed = inMemoryFilmRepository.removeLike(UNKNOWN_ID, FIRST_USER_ID);

        assertAll(
                () -> assertFalse(removed),
                () -> assertEquals(Set.of(FIRST_USER_ID), film.getLikes()));
    }

    @Test
    void findPopular_filmsWithLikes_returnsMostLikedFirst() {
        Film first = inMemoryFilmRepository.create(film("First"));
        Film second = inMemoryFilmRepository.create(film("Second"));
        Film third = inMemoryFilmRepository.create(film("Third"));
        inMemoryFilmRepository.addLike(second.getId(), FIRST_USER_ID);
        inMemoryFilmRepository.addLike(second.getId(), SECOND_USER_ID);
        inMemoryFilmRepository.addLike(second.getId(), THIRD_USER_ID);
        inMemoryFilmRepository.addLike(third.getId(), FIRST_USER_ID);
        inMemoryFilmRepository.addLike(third.getId(), SECOND_USER_ID);
        inMemoryFilmRepository.addLike(first.getId(), FIRST_USER_ID);

        assertAll(
                () -> assertEquals(List.of("Second", "Third", "First"), popularNames(10)),
                () -> assertEquals(List.of("Second", "Third"), popularNames(2)));
    }

    @Test
    void findPopular_equalLikes_keepsIdOrder() {
        inMemoryFilmRepository.create(film("First"));
        inMemoryFilmRepository.create(film("Second"));
        inMemoryFilmRepository.create(film("Third"));

        assertAll(
                () -> assertEquals(List.of("First", "Second", "Third"), popularNames(10)),
                () -> assertEquals(List.of("First"), popularNames(1)));
    }

    private List<String> storedNames() {
        return inMemoryFilmRepository.findAll().stream()
                .map(Film::getName)
                .toList();
    }

    private List<String> popularNames(Integer count) {
        return inMemoryFilmRepository.findPopular(count).stream()
                .map(Film::getName)
                .toList();
    }

    private static Film film(String name) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Description");
        film.setReleaseDate(LocalDate.of(1967, 3, 25));
        film.setDuration(100);
        return film;
    }
}
