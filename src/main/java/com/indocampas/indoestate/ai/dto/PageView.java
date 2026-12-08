package com.indocampas.indoestate.ai.dto;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

public record PageView<T>(List<T> items, int page, int size, long totalElements, boolean hasNext) {

    public static <S, T> PageView<T> of(Page<S> page, Function<S, T> mapper) {
        return new PageView<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.hasNext());
    }
}
