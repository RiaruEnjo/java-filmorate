package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.MpaRating;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FilmService {

    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final CatalogService catalogService;

    public FilmService(FilmStorage filmStorage,
                       UserStorage userStorage) {
        this(filmStorage, userStorage, new CatalogService());
    }

    @Autowired
    public FilmService(@Qualifier("filmDbStorage") FilmStorage filmStorage,
                       @Qualifier("userDbStorage") UserStorage userStorage,
                       CatalogService catalogService) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
        this.catalogService = catalogService;
    }

    public Film create(Film film) {
        validate(film);
        normalizeCatalogs(film);
        return filmStorage.create(film);
    }

    public Film update(Film film) {
        validate(film);

        Film existingFilm = filmStorage.findById(film.getId());
        normalizeCatalogs(film);
        film.setLikes(existingFilm.getLikes());

        return filmStorage.update(film);
    }

    public Film findById(int id) {
        return filmStorage.findById(id);
    }

    public Collection<Film> findAll() {
        return filmStorage.findAll();
    }

    @Transactional
    public void addLike(int id, int userId) {
        Film film = filmStorage.findById(id);
        userStorage.findById(userId);

        film.getLikes().add(userId);
        filmStorage.update(film);

        log.info("Пользователь {} поставил лайк фильму {}", userId, id);
    }

    @Transactional
    public void removeLike(int id, int userId) {
        Film film = filmStorage.findById(id);
        userStorage.findById(userId);

        film.getLikes().remove(userId);
        filmStorage.update(film);

        log.info("Пользователь {} удалил лайк фильма {}", userId, id);
    }

    public List<Film> getPopularFilms(int count) {
        if (count < 0) {
            throw new ValidationException(
                    "Количество фильмов не может быть отрицательным"
            );
        }

        return filmStorage.findAll().stream()
                .sorted(Comparator.comparingInt(
                        (Film film) -> film.getLikes().size()
                ).reversed())
                .limit(count)
                .toList();
    }

    private void normalizeCatalogs(Film film) {
        MpaRating rating = film.getMpa() == null
                ? null : catalogService.getRating(film.getMpa().id());
        LinkedHashSet<Genre> genres = new LinkedHashSet<>();
        if (film.getGenres() != null) {
            for (Genre genre : film.getGenres()) {
                if (genre == null) {
                    throw new ValidationException("Жанр не может быть null");
                }
                genres.add(catalogService.getGenre(genre.id()));
            }
        }
        film.setGenres(genres.stream()
                .sorted(Comparator.comparingInt(Genre::id))
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        film.setMpa(rating);
    }

    private void validate(Film film) {
        if (film == null) {
            log.warn("Передан пустой объект фильма");
            throw new ValidationException(
                    "Фильм не может быть null"
            );
        }

        if (film.getName() == null || film.getName().isBlank()) {
            log.warn("Название фильма не может быть пустым");
            throw new ValidationException(
                    "Название фильма не может быть пустым"
            );
        }

        if (film.getDescription() != null
                && film.getDescription().length() > 200) {
            log.warn("Описание фильма превышает 200 символов");
            throw new ValidationException(
                    "Максимальная длина описания — 200 символов"
            );
        }

        if (film.getReleaseDate() == null
                || film.getReleaseDate().isBefore(LocalDate.of(1895, 12, 28))) {
            log.warn("Некорректная дата релиза фильма");
            throw new ValidationException(
                    "Дата релиза не может быть раньше 28 декабря 1895 года"
            );
        }

        if (film.getDuration() <= 0) {
            log.warn("Продолжительность фильма должна быть положительной");
            throw new ValidationException(
                    "Продолжительность фильма должна быть положительным числом"
            );
        }
    }
}
