package ru.yandex.practicum.filmorate.repository.memory.impl;

import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.repository.FilmRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryFilmRepository implements FilmRepository {

    private final Map<Long, Film> films = new ConcurrentSkipListMap<>();
    private final AtomicLong idSequence = new AtomicLong();

    @Override
    public List<Film> findAll() {
        return List.copyOf(films.values());
    }

    @Override
    public Optional<Film> findById(Long id) {
        return Optional.ofNullable(films.get(id));
    }

    @Override
    public List<Film> findPopular(Integer count) {
        return films.values().stream()
                .sorted(Comparator.comparingInt((Film film) -> film.getLikes().size()).reversed())
                .limit(count)
                .toList();
    }

    @Override
    public Film create(Film film) {
        film.setId(idSequence.incrementAndGet());
        films.put(film.getId(), film);
        return film;
    }

    @Override
    public Optional<Film> update(Film film) {
        return Optional.ofNullable(films.computeIfPresent(film.getId(), (id, stored) -> {
            film.setLikes(stored.getLikes());
            return film;
        }));
    }

    @Override
    public Boolean addLike(Long filmId, Long userId) {
        Film film = films.get(filmId);
        if (film == null) {
            return false;
        }
        film.getLikes().add(userId);
        return true;
    }

    @Override
    public Boolean removeLike(Long filmId, Long userId) {
        Film film = films.get(filmId);
        if (film == null) {
            return false;
        }
        film.getLikes().remove(userId);
        return true;
    }
}
