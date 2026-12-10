# Cloud Service — Spring Boot

REST-сервис облачного хранения файлов по спецификации
`CloudServiceSpecification.yaml` (Netology diploma).

## Запуск

```bash
docker compose up --build
```

Сервис: http://localhost:8080/cloud
Postgres: localhost:5432 (clouddb / clouduser / cloudpass)

## Ручной запуск

```bash
mvn package
java -jar target/cloud-service-1.0.0.jar
```

Нужен Postgres с БД `clouddb`, пользователем `clouduser` / `cloudpass`.

## API

| Метод | Путь | Описание |
|---|---|---|
| POST | /cloud/login | {login, password} → {authToken} |
| POST | /cloud/logout | header auth-token |
| POST | /cloud/file?filename=... + multipart file | загрузка |
| GET | /cloud/file?filename=... | скачивание |
| DELETE | /cloud/file?filename=... | удаление |
| PUT | /cloud/file?filename=... + {name} | переименование |
| GET | /cloud/list?limit=... | список файлов |

## Дефолтный пользователь

login: `admin` password: `admin` (создаётся при старте, таблица `users`).
