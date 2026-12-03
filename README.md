# task-tracker

![CI](https://github.com/21Zaga/task-tracker/actions/workflows/ci.yml/badge.svg)

Pet-проект: REST API для трекера задач на Spring Boot и PostgreSQL. Пользователь создаёт категории и задачи, меняет статус задачи и получает список задач с фильтром по статусу. Тема нарочно простая — на собеседовании важнее, что понимаешь свой код, чем сложность идеи. Проект закрывает базовые требования Junior Java: Java Core и ООП, Spring Boot, Git, SQL, JUnit, Docker, CI/CD.

## Стек

- Java 21, Spring Boot 4.2
- Maven (Maven Wrapper)
- Spring Data JPA, Flyway
- PostgreSQL 16 (Docker / docker-compose)
- JUnit 5, Mockito, Testcontainers
- GitHub Actions (CI)
- Docker (многоэтапная сборка)

## Как запустить

```bash
# поднять PostgreSQL и приложение одной командой
docker compose up --build

# или только базу, а приложение из IDE
docker compose up -d db
./mvnw spring-boot:run
```

Приложение: `http://localhost:8080`

## Как прогнать тесты

```bash
mvn verify
# либо: ./mvnw verify
```

18 тестов на трёх уровнях: юнит (сервис, моки), контроллер (MockMvc), интеграционные (Testcontainers поднимает настоящий PostgreSQL в Docker на время прогона — docker-compose для тестов не нужен, но Docker Desktop должен быть запущен).

## Эндпоинты

| Метод  | Путь               | Что делает                        | Ответ |
|--------|--------------------|-----------------------------------|-------|
| GET    | `/api/tasks`       | список задач, фильтр `?status=`   | 200 |
| GET    | `/api/tasks/{id}`  | одна задача                       | 200 |
| POST   | `/api/tasks`       | создать                           | 201 |
| PUT    | `/api/tasks/{id}`  | обновить                          | 200 |
| DELETE | `/api/tasks/{id}`  | удалить                           | 204 |
| GET    | `/api/categories`  | список категорий                  | 200 |
| POST   | `/api/categories`  | создать категорию                 | 201 |

Пример тела POST `/api/tasks`:

```json
{
  "title": "Написать README",
  "description": "Описать запуск и тесты",
  "status": "TODO",
  "categoryId": 1
}
```

Статусы: `TODO`, `IN_PROGRESS`, `DONE`. Невалидное тело → 400, несущность → 404.

## Пример SQL-запроса с JOIN

Список задач с названием категории (в проекте — `TaskRepository.findAllWithCategoryName`):

```sql
select t.title, t.status, c.name
from task t
join category c on c.id = t.category_id
order by t.id;
```

Тот же запрос на JPQL:

```java
@Query("select t.title, t.status, c.name from Task t left join t.category c")
List<Object[]> findAllWithCategoryName();
```

## Структура проекта

```
src/main/java/com/example/tasktracker/
├── controller/   REST-эндпоинты (HTTP)
├── service/      бизнес-логика, транзакции
├── repository/   доступ к данным (Spring Data JPA)
├── model/        сущности: Task, Category, TaskStatus
├── dto/          формы запросов и ответов (наружу не отдаём сущности)
└── exception/    NotFoundException + глобальный обработчик (404/400)
```

## CI

При каждом push и в pull request GitHub Actions ставит JDK 21 и гоняет `mvn -B verify` — сборка и все 18 тестов. Сломанный код видно сразу: workflow `.github/workflows/ci.yml`.

## Что бы я улучшил

- авторизация (JWT) и привязка задач к пользователю;
- пагинация списка задач;
- Swagger/OpenAPI для документации эндпоинтов;
- PATCH для частичного обновления задач;
- отдельный Spring-профиль для тестов вместо дублирования настроек.