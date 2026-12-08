package com.ua.sportnutrition.web.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Вузький контракт пагінованої відповіді API без внутрішніх службових полів Spring {@link Page}.
 */
public record PageDto<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static <T> PageDto<T> from(Page<T> springPage) {
        return new PageDto<>(
                springPage.getContent(),
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages());
    }
}
