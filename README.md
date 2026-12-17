# Cloud Service — Spring Boot

REST-сервис облачного хранения файлов.

## Стек

- Java 17, Spring Boot 3.4.1
- PostgreSQL (Hibernate, ddl-auto: update)
- Maven, Docker, docker-compose
- JUnit 5, Mockito

## Архитектура

- **Настройки** — `src/main/resources/application.yml` (порт, БД, лимиты загрузки, логирование)
- **Файлы** — на диске, в директории `./data/user_<id>/` (настраивается через `storage.path`)
- **Метаданные и пользователи** — в PostgreSQL, таблицы `users` и `files`

Схема таблиц:
- `users`: id, login (unique), password
- `files`: id, filename, size, hash (md5), uploaded_at, owner_id → users.id

## Запуск через docker-compose

```bash
mvnw package -DskipTests
docker compose up --build
```

Сервис: http://localhost:8080
Postgres: localhost:5432 (clouddb / clouduser / cloudpass)

## Ручной запуск

```bash
mvnw package
java -jar target/diplom_netology-1.0.0.jar
```

Нужен Postgres с БД `clouddb`, пользователем `clouduser` / `cloudpass`.

## Авторизация

1. POST `/login` с `{"login":"...","password":"..."}` → в ответе токен в поле **`auth-token`**
2. Все последующие запросы (кроме `/login`) — с заголовком **`auth-token: <токен>`**
3. POST `/logout` — отзывает токен; последующие запросы с ним получают **401**

Невалидный/отозванный токен на любом методе → **401 Unauthorized**.

Дефолтный пользователь: login `admin`, password `admin` (создаётся при старте).

## API

| Метод | Путь | Описание |
|---|---|---|
| POST | /login | {login, password} → {auth-token} |
| POST | /logout | заголовок auth-token, отзывает токен |
| POST | /file?filename=... + multipart file | загрузка файла |
| GET | /file?filename=... | скачивание файла |
| DELETE | /file?filename=... | удаление файла |
| GET | /list?limit=... | список файлов пользователя |

## CORS

Настроен для фронтенда по адресу `http://localhost:8081` (класс `WebConfig`).

## Логирование

Логи пишутся в `logs/application.log` (ротация: 10 МБ, 7 файлов). Уровень: `ru.diplom_netology` — DEBUG.

## Тесты

```bash
mvnw test
```

- Unit-тесты: `AuthServiceTest` (6 тестов), `StorageServiceTest` (6 тестов) — Mockito