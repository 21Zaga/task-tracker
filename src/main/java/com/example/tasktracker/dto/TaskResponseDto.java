package com.example.tasktracker.dto;

import com.example.tasktracker.model.Task;
import com.example.tasktracker.model.TaskStatus;

import java.time.LocalDateTime;

/**
 * Отдаём наружу только DTO, а не саму сущность.
 */
public class TaskResponseDto {

    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private Long categoryId;
    private String categoryName;
    private LocalDateTime createdAt;

    public static TaskResponseDto from(Task task) {
        TaskResponseDto dto = new TaskResponseDto();
        dto.id = task.getId();
        dto.title = task.getTitle();
        dto.description = task.getDescription();
        dto.status = task.getStatus();
        dto.createdAt = task.getCreatedAt();
        if (task.getCategory() != null) {
            dto.categoryId = task.getCategory().getId();
            dto.categoryName = task.getCategory().getName();
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
