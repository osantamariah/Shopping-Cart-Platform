package com.shoppingcart.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class PageSortOrder {

    private String property;
    private String direction;
}
