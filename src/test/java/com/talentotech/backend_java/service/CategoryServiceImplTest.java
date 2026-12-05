package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.talentotech.backend_java.model.Category;
import com.talentotech.backend_java.repository.CategoryRepository;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void getAllReturnsCategoriesSortedByName() {
        Sort sort = Sort.by(Sort.Direction.ASC, "name");
        List<Category> categories = List.of(new Category(1L, "Remeras", null));
        when(categoryRepository.findAll(sort)).thenReturn(categories);

        assertSame(categories, categoryService.getAll());
        verify(categoryRepository).findAll(sort);
    }
}
