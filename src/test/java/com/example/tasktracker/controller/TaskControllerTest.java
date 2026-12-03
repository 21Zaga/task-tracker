package com.example.tasktracker.controller;

import com.example.tasktracker.dto.TaskCreateDto;
import com.example.tasktracker.exception.GlobalExceptionHandler;
import com.example.tasktracker.model.Category;
import com.example.tasktracker.model.Task;
import com.example.tasktracker.model.TaskStatus;
import com.example.tasktracker.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Тесты контроллера: поднимается только слой веб-моков,
 * без базы и без реального сервиса. Проверяем коды ответов и JSON.
 *
 * Boot 4: @MockBean заменён на @MockitoBean, @WebMvcTest переехал
 * в пакет spring-boot-starter-webmvc-test.
 */
@WebMvcTest(controllers = TaskController.class)
@Import(GlobalExceptionHandler.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    private Task task(String title, TaskStatus status) {
        Category category = new Category("home");
        category.setId(1L);
        return new Task(title, "desc", status, category);
    }

    @Test
    void getAllTasks_returnsJsonArray() throws Exception {
        Task task = task("clean up", TaskStatus.TODO);
        task.setId(1L);
        when(taskService.getAllTasks(null)).thenReturn(List.of(task));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("clean up"))
                .andExpect(jsonPath("$[0].status").value("TODO"))
                .andExpect(jsonPath("$[0].categoryName").value("home"));
    }

    @Test
    void getAllTasks_withStatusFilter_passesStatusToService() throws Exception {
        Task task = task("done thing", TaskStatus.DONE);
        task.setId(2L);
        when(taskService.getAllTasks(TaskStatus.DONE)).thenReturn(List.of(task));

        mockMvc.perform(get("/api/tasks").param("status", "DONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("DONE"));
    }

    @Test
    void getTaskById_whenMissing_returns404() throws Exception {
        when(taskService.getTaskById(404L))
                .thenThrow(new com.example.tasktracker.exception.NotFoundException("Task not found: 404"));

        mockMvc.perform(get("/api/tasks/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found: 404"));
    }

    @Test
    void createTask_whenBodyInvalid_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"no title here\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").exists());
    }

    @Test
    void createTask_whenValid_returns201AndBody() throws Exception {
        Task created = task("new task", TaskStatus.TODO);
        created.setId(10L);
        when(taskService.createTask(any(TaskCreateDto.class))).thenReturn(created);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"new task\",\"status\":\"TODO\",\"categoryId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("new task"));
    }

    @Test
    void deleteTask_returns204() throws Exception {
        mockMvc.perform(delete("/api/tasks/3"))
                .andExpect(status().isNoContent());
    }
}
