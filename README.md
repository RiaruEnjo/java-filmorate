# Filmorate

Filmorate — приложение для работы с фильмами и пользователями. Приложение использует встроенную H2 и JdbcTemplate для работы с реляционной базой данных с поддержкой жанров, возрастных рейтингов, лайков и дружеских связей.

## Схема базы данных

![ER-диаграмма базы данных Filmorate](docs/er-diagram.png)

[Диаграмма в SVG](docs/er-diagram.svg) · [SQL-схема и справочники](docs/schema.sql) · [Исходник диаграммы (Graphviz)](docs/er-diagram.dot)

### Таблицы и связи

| Таблица | Назначение |
| --- | --- |
| `users` | Пользователи: идентификатор, электронная почта, логин, имя и дата рождения. |
| `films` | Фильмы: идентификатор, название, описание, дата релиза, длительность и ссылка на рейтинг MPA. |
| `genres` | Справочник жанров: комедия, драма, мультфильм, триллер, документальный, боевик. |
| `mpa_ratings` | Справочник рейтингов MPA: G, PG, PG-13, R, NC-17. |
| `film_genres` | Связь «многие ко многим» между фильмами и жанрами. |
| `film_likes` | Связь «многие ко многим» между фильмами и пользователями, поставившими лайк. |
| `friendships` | Связь «многие ко многим» между пользователями с направлением запроса и статусом дружбы. |

У фильма может быть несколько жанров и не более одного рейтинга MPA. Для совместимости с текущей моделью допускается отсутствие рейтинга (`mpa_id IS NULL`). Первичный ключ в `film_genres` предотвращает повторное добавление одного жанра к фильму, а в `film_likes` — повторный лайк фильма одним пользователем. Число лайков вычисляется по таблице `film_likes`, а не хранится отдельно.

Дружба хранится одной строкой на пару пользователей: в `user_id` записывается меньший идентификатор, в `friend_id` — больший. `requested_by` указывает инициатора заявки, а второй участник является её получателем. Статус `PENDING` означает неподтверждённую заявку, `CONFIRMED` — подтверждённую дружбу. Подтверждённая связь действует в обе стороны. Составной первичный ключ и условие `user_id < friend_id` исключают дубликаты в обратном направлении и дружбу с самим собой.

В Java-модели `Film` жанры представлены множеством `Genre`, рейтинг — объектом `MpaRating`. В `User` связи представлены множеством `Friendship`, где явно указаны инициатор, получатель и `FriendshipStatus`. При сохранении в БД множество жанров и дружеские связи преобразуются в отдельные строки таблиц связей, а не в массивы в столбцах.

### Нормализация

- **1NF:** каждое поле хранит одно значение; жанры, лайки и дружба вынесены в отдельные таблицы связей.
- **2NF:** в таблицах с составными ключами нет атрибутов, зависящих только от части ключа. Статус и инициатор дружбы определяются всей парой пользователей.
- **3NF:** названия жанров и рейтингов хранятся в справочниках, а персональные данные — в `users`. Неключевые атрибуты не дублируются в таблицах связей и не зависят друг от друга.

Внешние ключи обеспечивают ссылочную целостность. Первичные ключи и индексы по внешним ключам поддерживают поиск связей, жанров, лайков и друзей.

## Примеры SQL-запросов

Запросы предназначены для проектируемой схемы. Параметры вида `:user_id` передаются приложением через именованные параметры или заменяются значениями при ручном запуске.

### Получение всех пользователей

```sql
SELECT user_id, email, login, name, birthday
FROM users
ORDER BY user_id;
```

### Получение всех фильмов и их рейтингов

```sql
SELECT f.film_id, f.name, f.description, f.release_date, f.duration,
       f.mpa_id, m.name AS mpa_name
FROM films AS f
LEFT JOIN mpa_ratings AS m ON f.mpa_id = m.mpa_id
ORDER BY f.film_id;
```

### Получение жанров фильма

```sql
SELECT g.genre_id, g.name
FROM film_genres AS fg
JOIN genres AS g ON fg.genre_id = g.genre_id
WHERE fg.film_id = :film_id
ORDER BY g.genre_id;
```

### Создание и обновление пользователя

```sql
INSERT INTO users (email, login, name, birthday)
VALUES (:email, :login, :name, :birthday);
```

```sql
UPDATE users
SET email = :email, login = :login, name = :name, birthday = :birthday
WHERE user_id = :user_id;
```

### Создание и обновление фильма

```sql
INSERT INTO films (name, description, release_date, duration, mpa_id)
VALUES (:name, :description, :release_date, :duration, :mpa_id);
```

```sql
UPDATE films
SET name = :name, description = :description, release_date = :release_date,
    duration = :duration, mpa_id = :mpa_id
WHERE film_id = :film_id;
```

Жанры добавляются в `film_genres` отдельно. При замене списка жанров старые связи удаляются, затем вставляются новые; обновление фильма и его жанров выполняется в одной транзакции.

```sql
INSERT INTO film_genres (film_id, genre_id)
VALUES (:film_id, :genre_id);
```

### Добавление и удаление лайка

```sql
INSERT INTO film_likes (film_id, user_id)
VALUES (:film_id, :user_id);
```

```sql
DELETE FROM film_likes
WHERE film_id = :film_id AND user_id = :user_id;
```

### Топ N популярных фильмов

```sql
SELECT f.film_id, f.name, f.description, f.release_date, f.duration,
       f.mpa_id, COUNT(l.user_id) AS likes_count
FROM films AS f
LEFT JOIN film_likes AS l ON f.film_id = l.film_id
GROUP BY f.film_id, f.name, f.description, f.release_date, f.duration, f.mpa_id
ORDER BY likes_count DESC, f.film_id ASC
LIMIT :count;
```

Фильмы без лайков также входят в выборку с количеством лайков, равным нулю. При одинаковом количестве лайков порядок определяется идентификатором фильма.

### Отправка запроса на дружбу

```sql
INSERT INTO friendships (user_id, friend_id, requested_by, status)
VALUES (
    CASE WHEN :requester_id < :recipient_id THEN :requester_id ELSE :recipient_id END,
    CASE WHEN :requester_id < :recipient_id THEN :recipient_id ELSE :requester_id END,
    :requester_id,
    'PENDING'
);
```

### Подтверждение дружбы

`current_user_id` — идентификатор получателя заявки, подтверждающего дружбу, `requester_id` — идентификатор инициатора. Приложение должно проверять, что операцию выполняет именно получатель, а не инициатор или посторонний пользователь.

```sql
UPDATE friendships
SET status = 'CONFIRMED'
WHERE user_id = CASE WHEN :requester_id < :current_user_id
                     THEN :requester_id ELSE :current_user_id END
  AND friend_id = CASE WHEN :requester_id < :current_user_id
                       THEN :current_user_id ELSE :requester_id END
  AND requested_by = :requester_id
  AND status = 'PENDING';
```

### Получение списка друзей пользователя

```sql
WITH confirmed_friends AS (
    SELECT user_id, friend_id
    FROM friendships
    WHERE status = 'CONFIRMED'
    UNION ALL
    SELECT friend_id AS user_id, user_id AS friend_id
    FROM friendships
    WHERE status = 'CONFIRMED'
)
SELECT u.user_id, u.email, u.login, u.name, u.birthday
FROM confirmed_friends AS cf
JOIN users AS u ON cf.friend_id = u.user_id
WHERE cf.user_id = :user_id
ORDER BY u.user_id;
```

### Получение общих друзей двух пользователей

```sql
WITH confirmed_friends AS (
    SELECT user_id, friend_id
    FROM friendships
    WHERE status = 'CONFIRMED'
    UNION ALL
    SELECT friend_id AS user_id, user_id AS friend_id
    FROM friendships
    WHERE status = 'CONFIRMED'
)
SELECT u.user_id, u.email, u.login, u.name, u.birthday
FROM confirmed_friends AS a
JOIN confirmed_friends AS b ON a.friend_id = b.friend_id
JOIN users AS u ON a.friend_id = u.user_id
WHERE a.user_id = :user_id AND b.user_id = :other_user_id
ORDER BY u.user_id;
```

Неподтверждённые заявки не включаются в списки друзей и общих друзей.

## Текущее состояние приложения

В текущем спринте реализовано проектирование схемы и дополнены модели. Приложение по-прежнему работает с данными в памяти. API справочников доступно по `GET /genres`, `GET /genres/{id}`, `GET /mpa` и `GET /mpa/{id}`. При создании и обновлении фильма идентификаторы сверяются со справочниками, названия подставляются автоматически, жанры сортируются по идентификатору без дубликатов. Неизвестный идентификатор возвращает HTTP 404.

Текущий API друзей возвращает направленные связи: добавление и удаление действуют только от имени указанного пользователя, встречное добавление подтверждает дружбу. Модель `Friendship` отражает статус пары. SQL-примеры выше описывают выборку именно подтверждённых друзей для проектируемой БД, а не текущее поведение API. SQL-схема находится в `docs/schema.sql` и не запускается автоматически; подключение БД относится к дальнейшей реализации.

Проект использует Java 21, Spring Boot и Maven. Команда для запуска тестов в локальном окружении с установленным Maven:

```bash
mvn test
```

## Запуск и проверка

Рабочая база: `jdbc:h2:file:./db/filmorate`. Тесты используют H2 в памяти.
Spring выполняет `src/main/resources/schema.sql` и `data.sql` при запуске;
повторная инициализация не удаляет пользовательские данные.

- `mvn clean verify` — сборка и тесты, включая DAO.
- `mvn checkstyle:check -Dcheckstyle.config.location=checkstyle.xml -Dcheckstyle.includeTestSourceDirectory=true` — проверка стиля.
- `mvn spring-boot:run` — запуск приложения.
- Для проверки сохранения создайте пользователя и фильм, добавьте лайк и дружбу,
  остановите приложение и запустите снова; запросите те же объекты по ID.
- Выполните коллекцию Postman из задания на чистой рабочей базе.
