package com.example.tasktracker.integration;

import com.example.tasktracker.dto.CategoryDto;
import com.example.tasktracker.dto.TaskCreateDto;
import com.example.tasktracker.model.Task;
import com.example.tasktracker.model.TaskStatus;
import com.example.tasktracker.service.TaskService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Интеграционные тесты: настоящий PostgreSQL поднимается в Docker на время
 * прогона, docker-compose для них не нужен.
 *
 * После запроса через API проверяем данные в БД через JdbcTemplate и SQL-запрос
 * с JOIN — именно это просят в вакансии: «как ты проверяешь, что данные попали
 * в базу?».
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class TaskApiIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("tracker")
            .withUsername("tracker")
            .withPassword("tracker");

    @DynamicPropertySource
    static void datasourceProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TaskService taskService;

    @PersistenceContext
    private EntityManager entityManager;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private Long createCategory(String name) throws Exception {
        ResponseEntity<String> resp = rest.postForEntity(
                "/api/categories", new CategoryDto(name), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode node = objectMapper.readTree(resp.getBody());
        return node.get("id").asLong();
    }

    @Test
    void createdTaskIsVisibleThroughApiAndSqlJoin() throws Exception {
        // 1) создаём категорию через API
        Long categoryId = createCategory("work");
        assertThat(categoryId).isNotNull();

        // 2) создаём задачу через API
        TaskCreateDto dto = new TaskCreateDto(
                "ship the pet-project", "with tests and CI", TaskStatus.TODO, categoryId);
        ResponseEntity<String> taskResp = rest.postForEntity("/api/tasks", dto, String.class);
        assertThat(taskResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(taskResp.getBody()).contains("ship the pet-project");

        // 3) проверяем в БД через SQL с JOIN — данные действительно на месте
        String categoryName = jdbc.queryForObject(
                "select c.name from task t join category c on c.id = t.category_id "
                        + "where t.title = ?",
                String.class, "ship the pet-project");
        assertThat(categoryName).isEqualTo("work");

        // 4) фильтр по статусу через GET
        ResponseEntity<String> filtered =
                rest.getForEntity("/api/tasks?status=TODO", String.class);
        assertThat(filtered.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(filtered.getBody()).contains("ship the pet-project");

        // 5) 404 на несуществующую задачу
        ResponseEntity<String> missing = rest.getForEntity("/api/tasks/999999", String.class);
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @Transactional
    void updateTask_thenRollback_leavesDbUnchanged() {
        // Демонстрация транзакции: @Transactional на тесте откатывает изменения
        // после выполнения метода. Без этой аннотации изменения остались бы в базе.
        Task created = taskService.createTask(
                new TaskCreateDto("temp task", null, TaskStatus.TODO, null));

        Task loaded = taskService.getTaskById(created.getId());
        loaded.setTitle("renamed task");
        loaded.setStatus(TaskStatus.DONE);

        // flush отправляет UPDATE в БД внутри текущей транзакции
        entityManager.flush();

        String titleInTx = jdbc.queryForObject(
                "select title from task where id = ?", String.class, created.getId());
        assertThat(titleInTx).isEqualTo("renamed task");
        // а после завершения теста Spring откатит транзакцию целиком
    }

    @Test
    void deleteTask_removesRowFromDatabase() {
        Task created = taskService.createTask(
                new TaskCreateDto("doomed task", null, TaskStatus.TODO, null));

        taskService.deleteTask(created.getId());

        Integer count = jdbc.queryForObject(
                "select count(*) from task where id = ?", Integer.class, created.getId());
        assertThat(count).isZero();
    }

    @Test
    void putTask_updatesRowThroughApi() throws Exception {
        Long categoryId = createCategory("home");

        Task created = taskService.createTask(
                new TaskCreateDto("before update", null, TaskStatus.TODO, null));

        String body = """
                {"title":"after update","description":"updated via PUT","status":"IN_PROGRESS","categoryId":%d}
                """.formatted(categoryId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> resp = rest.exchange(
                "/api/tasks/" + created.getId(), HttpMethod.PUT,
                new HttpEntity<>(body, headers),
                String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("after update");

        String statusInDb = jdbc.queryForObject(
                "select status from task where id = ?", String.class, created.getId());
        assertThat(statusInDb).isEqualTo("IN_PROGRESS");

        String categoryInDb = jdbc.queryForObject(
                "select c.name from task t join category c on c.id = t.category_id "
                        + "where t.id = ?",
                String.class, created.getId());
        assertThat(categoryInDb).isEqualTo("home");
    }
}
