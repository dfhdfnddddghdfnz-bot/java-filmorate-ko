package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.repository.FilmRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FilmService {

    private final FilmRepository inMemoryFilmRepository;
    private final UserService userService;

    public List<Film> findAll() {
        return inMemoryFilmRepository.findAll();
    }

    public Film getById(Long id) {
        return inMemoryFilmRepository.findById(id)
                .orElseThrow(() -> filmNotFound(id));
    }

    public List<Film> findPopular(Integer count) {
        List<Film> popular = inMemoryFilmRepository.findPopular(count);
        log.debug("Found {} popular films for count={}", popular.size(), count);
        return popular;
    }

    public Film create(Film film) {
        Film created = inMemoryFilmRepository.create(film);
        log.info("Film created: id={}, name='{}'", created.getId(), created.getName());
        return created;
    }

    public Film update(Film film) {
        Film updated = inMemoryFilmRepository.update(film)
                .orElseThrow(() -> filmNotFound(film.getId()));
        log.info("Film updated: id={}, name='{}'", updated.getId(), updated.getName());
        return updated;
    }

    public void addLike(Long id, Long userId) {
        userService.requireExists(userId);
        requireFound(inMemoryFilmRepository.addLike(id, userId), id);
        log.info("Like added: filmId={}, userId={}", id, userId);
    }

    public void removeLike(Long id, Long userId) {
        userService.requireExists(userId);
        requireFound(inMemoryFilmRepository.removeLike(id, userId), id);
        log.info("Like removed: filmId={}, userId={}", id, userId);
    }

    private static void requireFound(Boolean found, Long id) {
        if (!Boolean.TRUE.equals(found)) {
            throw filmNotFound(id);
        }
    }

    private static NotFoundException filmNotFound(Long id) {
        return new NotFoundException("Film with id=%d not found".formatted(id));
    }
}
