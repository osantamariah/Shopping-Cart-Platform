package com.shoppingcart.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Map;

@Getter
@Builder
@AllArgsConstructor
public class ProductServiceErrorResponse {

    private Instant timestamp;
    private int status;
    private String title;
    private String detail;
    private String path;
    private Map<String, String> errors;
}
