package com.example.tasktracker.dto;

import com.example.tasktracker.model.Category;

public class CategoryResponseDto {

    private Long id;
    private String name;

    public static CategoryResponseDto from(Category category) {
        CategoryResponseDto dto = new CategoryResponseDto();
        dto.id = category.getId();
        dto.name = category.getName();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
