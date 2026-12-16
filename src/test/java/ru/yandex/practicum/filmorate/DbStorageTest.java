package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Friendship;
import ru.yandex.practicum.filmorate.model.FriendshipStatus;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.MpaRating;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.CatalogDbStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmDbStorage;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JdbcTest
@AutoConfigureTestDatabase
@Import({UserDbStorage.class, FilmDbStorage.class, CatalogDbStorage.class})
class DbStorageTest {
    @Autowired
    private UserDbStorage users;
    @Autowired
    private FilmDbStorage films;
    @Autowired
    private CatalogDbStorage catalog;

    @Test
    void userCrudAndFriendship() {
        User first = createUser("first");
        User second = createUser("second");
        first.setName("Updated");
        first.getFriendships().add(new Friendship(first.getId(), second.getId(), FriendshipStatus.PENDING));
        users.update(first);
        assertThat(users.findById(first.getId()).getName()).isEqualTo("Updated");
        assertThat(users.findById(first.getId()).getFriends()).containsExactly(second.getId());
        assertThat(users.findById(second.getId()).getFriends()).isEmpty();
        assertThat(users.findAll()).hasSize(2);
        users.delete(first.getId());
        assertThat(users.findById(second.getId()).getFriendships()).isEmpty();
        assertThatThrownBy(() -> users.findById(first.getId())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void filmCrudAndRelations() {
        User user = createUser("viewer");
        Film film = new Film();
        film.setName("Film");
        film.setDescription("Description");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(100);
        film.setMpa(new MpaRating(1, "G"));
        film.getGenres().add(new Genre(1, "Комедия"));
        film = films.create(film);
        film.getLikes().add(user.getId());
        film.setName("Updated");
        films.update(film);
        int id = film.getId();
        Film saved = films.findById(id);
        assertThat(saved.getName()).isEqualTo("Updated");
        assertThat(saved.getLikes()).containsExactly(user.getId());
        assertThat(saved.getGenres()).containsExactly(new Genre(1, "Комедия"));
        assertThat(saved.getMpa()).isEqualTo(new MpaRating(1, "G"));
        assertThat(films.findAll()).hasSize(1);
        films.delete(id);
        assertThatThrownBy(() -> films.findById(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void catalogIsInitialized() {
        assertThat(catalog.getGenres()).hasSize(6);
        assertThat(catalog.getRatings()).hasSize(5);
    }

    private User createUser(String login) {
        User user = new User();
        user.setLogin(login);
        user.setName(login);
        user.setEmail(login + "@example.com");
        user.setBirthday(LocalDate.of(2000, 1, 1));
        return users.create(user);
    }
}
