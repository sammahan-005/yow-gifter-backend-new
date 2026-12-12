package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.CategoryDto;
import com.yowyob.demo.adapter.out.persistence.repository.CategoryJpaRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CategoryService {

    private final CategoryJpaRepository categoryRepository;

    public CategoryService(CategoryJpaRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryDto> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(DtoMapper::toCategoryDto)
                .toList();
    }
}

