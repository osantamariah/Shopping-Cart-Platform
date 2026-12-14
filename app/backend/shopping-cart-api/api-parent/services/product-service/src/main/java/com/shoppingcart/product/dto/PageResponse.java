package com.shoppingcart.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean first;
    private boolean last;
    private List<PageSortOrder> sort;

    public static <T> PageResponse<T> from(Page<T> page) {
        List<PageSortOrder> sortOrders = page.getSort().stream()
                .map(order -> PageSortOrder.builder()
                        .property(order.getProperty())
                        .direction(order.getDirection().name())
                        .build())
                .toList();

        return PageResponse.<T>builder()
                .content(page.getContent())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .sort(sortOrders)
                .build();
    }
}
