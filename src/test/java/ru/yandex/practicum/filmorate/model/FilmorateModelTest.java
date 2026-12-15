package ru.yandex.practicum.filmorate.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilmorateModelTest {

    @Test
    void filmCanHaveSeveralGenresAndOneMpaRating() {
        Film film = new Film();
        assertTrue(film.getGenres().isEmpty());
        assertNull(film.getMpa());

        Genre comedy = new Genre(1, "Комедия");
        Genre drama = new Genre(2, "Драма");
        MpaRating rating = new MpaRating(2, "PG");

        film.getGenres().add(comedy);
        film.getGenres().add(drama);
        film.getGenres().add(new Genre(1, "Комедия"));
        film.setMpa(rating);

        assertEquals(2, film.getGenres().size());
        assertTrue(film.getGenres().contains(comedy));
        assertTrue(film.getGenres().contains(drama));
        assertEquals(rating, film.getMpa());
    }

    @Test
    void userCanRepresentBothFriendshipStatusesAndRequestDirection() {
        User user = new User();
        user.setId(1);
        assertTrue(user.getFriendships().isEmpty());

        Friendship pending = new Friendship(2, 1, FriendshipStatus.PENDING);
        Friendship confirmed = new Friendship(1, 3, FriendshipStatus.CONFIRMED);
        user.getFriendships().add(pending);
        user.getFriendships().add(confirmed);

        assertEquals(2, user.getFriendships().size());
        assertEquals(FriendshipStatus.PENDING, pending.status());
        assertEquals(2, pending.requesterId());
        assertEquals(1, pending.recipientId());
        assertEquals(FriendshipStatus.CONFIRMED, confirmed.status());
        assertTrue(user.getFriendships().contains(confirmed));
    }
}
