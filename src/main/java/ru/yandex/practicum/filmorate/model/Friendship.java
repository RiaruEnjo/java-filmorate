package ru.yandex.practicum.filmorate.model;

public record Friendship(int requesterId, int recipientId, FriendshipStatus status) {
}
