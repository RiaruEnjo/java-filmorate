package ru.yandex.practicum.filmorate.storage.film;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class InMemoryFilmStorage implements FilmStorage {

    private final Map<Integer, Film> films = new HashMap<>();
    private int nextId = 1;

    @Override
    public Film create(Film film) {
        film.setId(nextId++);
        films.put(film.getId(), film);

        log.info("Добавлен фильм: {}", film);
        return film;
    }

    @Override
    public Film update(Film film) {
        findById(film.getId());

        films.put(film.getId(), film);

        log.info("Обновлён фильм: {}", film);
        return film;
    }

    @Override
    public void delete(int id) {
        findById(id);
        films.remove(id);

        log.info("Удалён фильм с id {}", id);
    }

    @Override
    public Film findById(int id) {
        Film film = films.get(id);

        if (film == null) {
            log.warn("Фильм с id {} не найден", id);
            throw new NotFoundException("Фильм не найден");
        }

        return film;
    }

    @Override
    public Collection<Film> findAll() {
        return films.values();
    }
}