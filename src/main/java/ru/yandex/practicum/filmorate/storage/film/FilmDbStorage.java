package ru.yandex.practicum.filmorate.storage.film;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.MpaRating;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Repository
public class FilmDbStorage implements FilmStorage {
    private final JdbcTemplate jdbc;

    public FilmDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public Film create(Film film) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(
                    "INSERT INTO films (name, description, release_date, duration, mpa_id) VALUES (?, ?, ?, ?, ?)",
                    new String[]{"film_id"});
            Object[] values = values(film);
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            return statement;
        }, keys);
        film.setId(Objects.requireNonNull(keys.getKey()).intValue());
        saveRelations(film);
        return findById(film.getId());
    }

    @Override
    @Transactional
    public Film update(Film film) {
        Object[] values = java.util.Arrays.copyOf(values(film), 6);
        values[5] = film.getId();
        int changed = jdbc.update("UPDATE films SET name = ?, description = ?, release_date = ?, duration = ?, "
                + "mpa_id = ? WHERE film_id = ?", values);
        if (changed == 0) {
            throw new NotFoundException("Объект не найден");
        }
        saveRelations(film);
        return findById(film.getId());
    }

    @Override
    public void delete(int id) {
        if (jdbc.update("DELETE FROM films WHERE film_id = ?", id) == 0) {
            throw new NotFoundException("Объект не найден");
        }
    }

    @Override
    public Film findById(int id) {
        List<Film> result = jdbc.query("SELECT * FROM films WHERE film_id = ?", this::map, id);
        if (result.isEmpty()) {
            throw new NotFoundException("Объект не найден");
        }
        return hydrate(result.getFirst());
    }

    @Override
    public Collection<Film> findAll() {
        return jdbc.query("SELECT * FROM films ORDER BY film_id", this::map).stream()
                .map(this::hydrate).toList();
    }

    private Object[] values(Film film) {
        return new Object[]{film.getName(), film.getDescription(), film.getReleaseDate(), film.getDuration(),
                film.getMpa() == null ? null : film.getMpa().id()};
    }

    private Film map(ResultSet rs, int row) throws SQLException {
        Film film = new Film();
        film.setId(rs.getInt("film_id"));
        film.setName(rs.getString("name"));
        film.setDescription(rs.getString("description"));
        film.setReleaseDate(rs.getDate("release_date").toLocalDate());
        film.setDuration(rs.getInt("duration"));
        Integer mpaId = rs.getObject("mpa_id", Integer.class);
        if (mpaId != null) {
            film.setMpa(jdbc.queryForObject("SELECT name FROM mpa_ratings WHERE mpa_id = ?",
                    (rating, index) -> new MpaRating(mpaId, rating.getString("name")), mpaId));
        }
        return film;
    }

    private Film hydrate(Film film) {
        film.getGenres().addAll(jdbc.query("SELECT g.genre_id, g.name FROM genres g "
                        + "JOIN film_genres fg ON g.genre_id = fg.genre_id WHERE fg.film_id = ? ORDER BY g.genre_id",
                (rs, row) -> new Genre(rs.getInt("genre_id"), rs.getString("name")), film.getId()));
        film.getLikes().addAll(jdbc.queryForList("SELECT user_id FROM film_likes WHERE film_id = ?",
                Integer.class, film.getId()));
        return film;
    }

    private void saveRelations(Film film) {
        jdbc.update("DELETE FROM film_genres WHERE film_id = ?", film.getId());
        for (Genre genre : film.getGenres()) {
            jdbc.update("INSERT INTO film_genres (film_id, genre_id) VALUES (?, ?)", film.getId(), genre.id());
        }
        jdbc.update("DELETE FROM film_likes WHERE film_id = ?", film.getId());
        for (Integer userId : film.getLikes()) {
            jdbc.update("INSERT INTO film_likes (film_id, user_id) VALUES (?, ?)", film.getId(), userId);
        }
    }
}
