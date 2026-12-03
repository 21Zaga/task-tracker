package com.example.tasktracker.service;

import com.example.tasktracker.dto.TaskCreateDto;
import com.example.tasktracker.dto.TaskUpdateDto;
import com.example.tasktracker.exception.NotFoundException;
import com.example.tasktracker.model.Category;
import com.example.tasktracker.model.Task;
import com.example.tasktracker.model.TaskStatus;
import com.example.tasktracker.repository.CategoryRepository;
import com.example.tasktracker.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Юнит-тесты: репозиторий замокан, Spring Boot не поднимается.
 * Так тесты бегут за доли секунды и не требуют Docker.
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private TaskService taskService;

    private final Category category = new Category("work");

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository, categoryRepository);
    }

    @Test
    void getAllTasks_returnsTasksFromRepository() {
        Task task = new Task("buy milk", null, TaskStatus.TODO, null);
        when(taskRepository.findAllWithCategory()).thenReturn(List.of(task));

        List<Task> result = taskService.getAllTasks(null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("buy milk");
    }

    @Test
    void getAllTasks_withStatus_usesFilterMethod() {
        when(taskRepository.findByStatusWithCategory(TaskStatus.DONE))
                .thenReturn(List.of(new Task("done task", null, TaskStatus.DONE, null)));

        List<Task> result = taskService.getAllTasks(TaskStatus.DONE);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(TaskStatus.DONE);
        verify(taskRepository).findByStatusWithCategory(TaskStatus.DONE);
    }

    @Test
    void getTaskById_whenExists_returnsTask() {
        Task task = new Task("existing", null, TaskStatus.TODO, null);
        task.setId(1L);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        Task result = taskService.getTaskById(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getTaskById_whenMissing_throwsNotFound() {
        when(taskRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTaskById(42L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void createTask_withCategory_savesTask() {
        TaskCreateDto dto = new TaskCreateDto("write tests", "unit + mvc", TaskStatus.TODO, 1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.createTask(dto);

        assertThat(result.getTitle()).isEqualTo("write tests");
        assertThat(result.getCategory().getName()).isEqualTo("work");
        verify(taskRepository).save(result);
    }

    @Test
    void createTask_withUnknownCategory_throwsNotFound() {
        TaskCreateDto dto = new TaskCreateDto("t", null, TaskStatus.TODO, 99L);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.createTask(dto))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateTask_changesTitleStatusAndCategory() {
        Task task = new Task("old title", "old", TaskStatus.TODO, null);
        task.setId(5L);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskUpdateDto dto = new TaskUpdateDto();
        dto.setTitle("new title");
        dto.setDescription("new desc");
        dto.setStatus(TaskStatus.IN_PROGRESS);
        dto.setCategoryId(2L);

        Task updated = taskService.updateTask(5L, dto);

        assertThat(updated.getTitle()).isEqualTo("new title");
        assertThat(updated.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(updated.getCategory().getName()).isEqualTo("work");
    }

    @Test
    void deleteTask_deletesExistingTask() {
        Task task = new Task("to delete", null, TaskStatus.TODO, null);
        task.setId(7L);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

        taskService.deleteTask(7L);

        verify(taskRepository).delete(task);
    }
}
