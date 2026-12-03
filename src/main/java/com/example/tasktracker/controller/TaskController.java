package com.example.tasktracker.controller;

import com.example.tasktracker.dto.TaskCreateDto;
import com.example.tasktracker.dto.TaskResponseDto;
import com.example.tasktracker.dto.TaskUpdateDto;
import com.example.tasktracker.model.TaskStatus;
import com.example.tasktracker.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<TaskResponseDto> getAllTasks(@RequestParam(required = false) TaskStatus status) {
        return taskService.getAllTasks(status).stream()
                .map(TaskResponseDto::from)
                .toList();
    }

    @GetMapping("/{id}")
    public TaskResponseDto getTaskById(@PathVariable Long id) {
        return TaskResponseDto.from(taskService.getTaskById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponseDto createTask(@Valid @RequestBody TaskCreateDto dto) {
        return TaskResponseDto.from(taskService.createTask(dto));
    }

    @PutMapping("/{id}")
    public TaskResponseDto updateTask(@PathVariable Long id, @Valid @RequestBody TaskUpdateDto dto) {
        return TaskResponseDto.from(taskService.updateTask(id, dto));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
    }
}
