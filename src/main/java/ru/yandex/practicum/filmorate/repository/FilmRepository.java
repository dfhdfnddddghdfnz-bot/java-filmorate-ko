package ru.yandex.practicum.filmorate.repository;

import ru.yandex.practicum.filmorate.model.Film;

import java.util.List;
import java.util.Optional;

public interface FilmRepository {

    List<Film> findAll();

    Optional<Film> findById(Long id);

    List<Film> findPopular(Integer count);

    Film create(Film film);

    Optional<Film> update(Film film);

    Boolean addLike(Long filmId, Long userId);

    Boolean removeLike(Long filmId, Long userId);
}
