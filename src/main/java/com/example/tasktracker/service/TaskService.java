package com.example.tasktracker.service;

import com.example.tasktracker.dto.TaskCreateDto;
import com.example.tasktracker.dto.TaskUpdateDto;
import com.example.tasktracker.model.Category;
import com.example.tasktracker.model.Task;
import com.example.tasktracker.model.TaskStatus;
import com.example.tasktracker.repository.CategoryRepository;
import com.example.tasktracker.repository.TaskRepository;
import com.example.tasktracker.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Вся бизнес-логика живёт здесь, а не в контроллере.
 * Зависимости получаем через конструктор: так проще писать тесты
 * (в тесте просто подставляем мок репозитория, без reflection и @Autowired на поле).
 */
@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final CategoryRepository categoryRepository;

    public TaskService(TaskRepository taskRepository, CategoryRepository categoryRepository) {
        this.taskRepository = taskRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<Task> getAllTasks(TaskStatus status) {
        if (status != null) {
            return taskRepository.findByStatusWithCategory(status);
        }
        return taskRepository.findAllWithCategory();
    }

    @Transactional(readOnly = true)
    public Task getTaskById(Long id) {
        return taskRepository.findById(id)
                .map(task -> {
                    // принудительно подтягиваем категорию в той же транзакции,
                    // иначе DTO увидит неинициализированную ленивую связь
                    if (task.getCategory() != null) {
                        task.getCategory().getName();
                    }
                    return task;
                })
                .orElseThrow(() -> new NotFoundException("Task not found: " + id));
    }

    @Transactional
    public Task createTask(TaskCreateDto dto) {
        Category category = null;
        if (dto.getCategoryId() != null) {
            category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Category not found: " + dto.getCategoryId()));
        }
        Task task = new Task(dto.getTitle(), dto.getDescription(), dto.getStatus(), category);
        return taskRepository.save(task);
    }

    @Transactional
    public Task updateTask(Long id, TaskUpdateDto dto) {
        Task task = getTaskById(id);
        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new NotFoundException("Category not found: " + dto.getCategoryId()));

        task.setTitle(dto.getTitle());
        task.setDescription(dto.getDescription());
        task.setStatus(dto.getStatus());
        task.setCategory(category);
        return taskRepository.save(task);
    }

    @Transactional
    public void deleteTask(Long id) {
        Task task = getTaskById(id);
        taskRepository.delete(task);
    }
}
