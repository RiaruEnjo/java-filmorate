package ru.yandex.practicum.filmorate.storage;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.MpaRating;

import java.util.List;

@Repository
public class CatalogDbStorage {
    private final JdbcTemplate jdbc;

    public CatalogDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Genre> getGenres() {
        return jdbc.query("SELECT genre_id, name FROM genres ORDER BY genre_id",
                (rs, row) -> new Genre(rs.getInt("genre_id"), rs.getString("name")));
    }

    public List<MpaRating> getRatings() {
        return jdbc.query("SELECT mpa_id, name FROM mpa_ratings ORDER BY mpa_id",
                (rs, row) -> new MpaRating(rs.getInt("mpa_id"), rs.getString("name")));
    }
}
