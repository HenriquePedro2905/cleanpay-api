package com.CleanPay.api.application.usecase.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageResponseTest {

    @Nested
    @DisplayName("from - Spring Page para PageResponse")
    class From {

        @Test
        @DisplayName("Deve converter Spring Page para PageResponse corretamente")
        void shouldConvertSpringPageToPageResponseCorrectly() {
            List<String> content = List.of("Item A", "Item B");
            PageRequest pageRequest = PageRequest.of(1, 5);
            Page<String> springPage = new PageImpl<>(content, pageRequest, 12);

            PageResponse<String> result = PageResponse.from(springPage);

            assertEquals(content, result.data());
            assertEquals(1, result.page());
            assertEquals(5, result.size());
            assertEquals(12, result.totalItems());
            assertEquals(3, result.totalPages());
        }
        
        @Test
        @DisplayName("Deve converter Spring Page vazio para PageResponse")
        void shouldConvertEmptySpringPageToPageResponse() {
            List<String> content = List.of();
            PageRequest pageRequest = PageRequest.of(0, 10);
            Page<String> springPage = new PageImpl<>(content, pageRequest, 0);

            PageResponse<String> result = PageResponse.from(springPage);

            assertEquals(content, result.data());
            assertEquals(0, result.page());
            assertEquals(10, result.size());
            assertEquals(0, result.totalItems());
            assertEquals(0, result.totalPages());
        }
    }
}
