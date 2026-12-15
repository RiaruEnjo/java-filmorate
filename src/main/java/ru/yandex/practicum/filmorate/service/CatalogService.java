package ru.yandex.practicum.filmorate.service;

import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.MpaRating;

import java.util.List;

@Service
public class CatalogService {

    private static final List<Genre> GENRES = List.of(
            new Genre(1, "Комедия"),
            new Genre(2, "Драма"),
            new Genre(3, "Мультфильм"),
            new Genre(4, "Триллер"),
            new Genre(5, "Документальный"),
            new Genre(6, "Боевик")
    );
    private static final List<MpaRating> RATINGS = List.of(
            new MpaRating(1, "G"),
            new MpaRating(2, "PG"),
            new MpaRating(3, "PG-13"),
            new MpaRating(4, "R"),
            new MpaRating(5, "NC-17")
    );

    public List<Genre> getGenres() {
        return GENRES;
    }

    public Genre getGenre(int id) {
        return GENRES.stream()
                .filter(genre -> genre.id() == id)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Жанр не найден"));
    }

    public List<MpaRating> getRatings() {
        return RATINGS;
    }

    public MpaRating getRating(int id) {
        return RATINGS.stream()
                .filter(rating -> rating.id() == id)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Рейтинг MPA не найден"));
    }
}
