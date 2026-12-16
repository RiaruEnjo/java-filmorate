package ru.yandex.practicum.filmorate.storage.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.Friendship;
import ru.yandex.practicum.filmorate.model.FriendshipStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Repository
public class UserDbStorage implements UserStorage {
    private final JdbcTemplate jdbc;

    public UserDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public User create(User user) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(
                    "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)",
                    new String[]{"user_id"});
            Object[] values = values(user);
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            return statement;
        }, keys);
        user.setId(Objects.requireNonNull(keys.getKey()).intValue());
        saveRelations(user);
        return findById(user.getId());
    }

    @Override
    @Transactional
    public User update(User user) {
        Object[] values = java.util.Arrays.copyOf(values(user), 5);
        values[4] = user.getId();
        int changed = jdbc.update("UPDATE users SET email = ?, login = ?, name = ?, birthday = ? "
                + "WHERE user_id = ?", values);
        if (changed == 0) {
            throw new NotFoundException("Объект не найден");
        }
        saveRelations(user);
        return findById(user.getId());
    }

    @Override
    public void delete(int id) {
        if (jdbc.update("DELETE FROM users WHERE user_id = ?", id) == 0) {
            throw new NotFoundException("Объект не найден");
        }
    }

    @Override
    public User findById(int id) {
        List<User> result = jdbc.query("SELECT * FROM users WHERE user_id = ?", this::map, id);
        if (result.isEmpty()) {
            throw new NotFoundException("Объект не найден");
        }
        return hydrate(result.getFirst());
    }

    @Override
    public Collection<User> findAll() {
        return jdbc.query("SELECT * FROM users ORDER BY user_id", this::map).stream()
                .map(this::hydrate).toList();
    }

    private Object[] values(User user) {
        return new Object[]{user.getEmail(), user.getLogin(), user.getName(), user.getBirthday()};
    }

    private User map(ResultSet rs, int row) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("user_id"));
        user.setEmail(rs.getString("email"));
        user.setLogin(rs.getString("login"));
        user.setName(rs.getString("name"));
        user.setBirthday(rs.getDate("birthday").toLocalDate());
        return user;
    }

    private User hydrate(User user) {
        user.getFriendships().addAll(jdbc.query("SELECT * FROM friendships WHERE user_id = ? OR friend_id = ?",
                (rs, row) -> {
                    int requester = rs.getInt("requested_by");
                    int recipient = requester == rs.getInt("user_id") ? rs.getInt("friend_id") : rs.getInt("user_id");
                    return new Friendship(requester, recipient, FriendshipStatus.valueOf(rs.getString("status")));
                }, user.getId(), user.getId()));
        for (Friendship link : user.getFriendships()) {
            if (link.requesterId() == user.getId()) {
                user.getFriends().add(link.recipientId());
            } else if (link.status() == FriendshipStatus.CONFIRMED) {
                user.getFriends().add(link.requesterId());
            }
        }
        return user;
    }

    private void saveRelations(User user) {
        jdbc.update("DELETE FROM friendships WHERE user_id = ? OR friend_id = ?", user.getId(), user.getId());
        for (Friendship link : user.getFriendships()) {
            jdbc.update("INSERT INTO friendships (user_id, friend_id, requested_by, status) VALUES (?, ?, ?, ?)",
                    Math.min(link.requesterId(), link.recipientId()), Math.max(link.requesterId(), link.recipientId()),
                    link.requesterId(), link.status().name());
        }
    }
}
