package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.Friendship;
import ru.yandex.practicum.filmorate.model.FriendshipStatus;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class UserService {

    private final UserStorage userStorage;

    @Autowired
    public UserService(@Qualifier("userDbStorage") UserStorage userStorage) {
        this.userStorage = userStorage;
    }

    public User create(User user) {
        validate(user);

        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(user.getLogin());
        }

        return userStorage.create(user);
    }

    public User update(User user) {
        validate(user);

        User existingUser = userStorage.findById(user.getId());

        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(user.getLogin());
        }

        user.setFriends(existingUser.getFriends());
        user.setFriendships(existingUser.getFriendships());

        return userStorage.update(user);
    }

    public User findById(int id) {
        return userStorage.findById(id);
    }

    public Collection<User> findAll() {
        return userStorage.findAll();
    }

    @Transactional
    public void addFriend(int id, int friendId) {
        User user = userStorage.findById(id);
        User friend = userStorage.findById(friendId);

        if (id == friendId) {
            throw new ValidationException(
                    "Нельзя добавить самого себя в друзья"
            );
        }

        if (user.getFriends().add(friendId)) {
            synchronizeFriendship(user, friend, id);
            userStorage.update(user);
        }

        log.info("Пользователь {} добавил в друзья пользователя {}", id, friendId);
    }

    @Transactional
    public void removeFriend(int id, int friendId) {
        User user = userStorage.findById(id);
        User friend = userStorage.findById(friendId);

        if (user.getFriends().remove(friendId)) {
            synchronizeFriendship(user, friend, friendId);
            userStorage.update(user);
        }

        log.info("Пользователь {} удалил из друзей пользователя {}", id, friendId);
    }

    private void synchronizeFriendship(User user, User friend, int requesterId) {
        int id = user.getId();
        int friendId = friend.getId();
        Friendship existing = user.getFriendships().stream()
                .filter(link -> isSamePair(link, id, friendId))
                .findFirst().orElse(null);
        user.getFriendships().removeIf(link -> isSamePair(link, id, friendId));
        friend.getFriendships().removeIf(link -> isSamePair(link, id, friendId));

        boolean outgoing = user.getFriends().contains(friendId);
        boolean incoming = friend.getFriends().contains(id);
        if (!outgoing && !incoming) {
            return;
        }
        Friendship link;
        if (outgoing && incoming) {
            int initiator = existing == null ? requesterId : existing.requesterId();
            link = new Friendship(initiator, initiator == id ? friendId : id,
                    FriendshipStatus.CONFIRMED);
        } else {
            link = new Friendship(outgoing ? id : friendId, outgoing ? friendId : id,
                    FriendshipStatus.PENDING);
        }
        user.getFriendships().add(link);
        friend.getFriendships().add(link);
    }

    private boolean isSamePair(Friendship link, int id, int friendId) {
        return (link.requesterId() == id && link.recipientId() == friendId)
                || (link.requesterId() == friendId && link.recipientId() == id);
    }

    public List<User> getFriends(int id) {
        User user = userStorage.findById(id);

        return user.getFriends().stream()
                .map(userStorage::findById)
                .toList();
    }

    public List<User> getCommonFriends(int id, int otherId) {
        User user = userStorage.findById(id);
        User other = userStorage.findById(otherId);

        Set<Integer> commonFriends = new HashSet<>(user.getFriends());
        commonFriends.retainAll(other.getFriends());

        return commonFriends.stream()
                .map(userStorage::findById)
                .toList();
    }

    private void validate(User user) {
        if (user == null) {
            log.warn("Передан пустой объект пользователя");
            throw new ValidationException(
                    "Пользователь не может быть null"
            );
        }

        if (user.getEmail() == null
                || user.getEmail().isBlank()
                || !user.getEmail().contains("@")) {
            log.warn("Некорректная электронная почта");
            throw new ValidationException(
                    "Электронная почта не может быть пустой и должна содержать @"
            );
        }

        if (user.getLogin() == null
                || user.getLogin().isBlank()
                || user.getLogin().contains(" ")) {
            log.warn("Некорректный логин пользователя");
            throw new ValidationException(
                    "Логин не может быть пустым или содержать пробелы"
            );
        }

        if (user.getBirthday() == null
                || user.getBirthday().isAfter(LocalDate.now())) {
            log.warn("Некорректная дата рождения пользователя");
            throw new ValidationException(
                    "Дата рождения не может быть в будущем"
            );
        }
    }
}
