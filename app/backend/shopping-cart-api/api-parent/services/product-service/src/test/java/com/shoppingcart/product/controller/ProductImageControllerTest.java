package com.shoppingcart.product.controller;

import com.shoppingcart.product.dto.ProductImageRequest;
import com.shoppingcart.product.dto.ProductImageResponse;
import com.shoppingcart.product.service.ProductImageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductImageController.class)
class ProductImageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductImageService productImageService;

    @Test
    void getProductImagesReturns200() throws Exception {
        when(productImageService.getProductImages(100L))
                .thenReturn(List.of(ProductImageResponse.builder()
                        .id(10L).imageUrl("https://example.com/image.jpg").build()));

        mockMvc.perform(get("/api/v1/products/100/images"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void addProductImageValidReturns201() throws Exception {
        when(productImageService.addProductImage(eq(100L), eq(1), any(ProductImageRequest.class)))
                .thenReturn(ProductImageResponse.builder()
                        .id(10L).imageUrl("https://example.com/image.jpg").build());

        mockMvc.perform(post("/api/v1/products/100/images")
                        .param("expectedProductVersion", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageUrl":"https://example.com/image.jpg",
                                  "altText":"Example",
                                  "displayOrder":1,
                                  "isPrimary":0
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/products/100/images/10"))
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void addProductImageInvalidReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/products/100/images")
                        .param("expectedProductVersion", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageUrl":"",
                                  "displayOrder":0,
                                  "isPrimary":2
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateProductImageValidReturns200() throws Exception {
        when(productImageService.updateProductImage(eq(100L), eq(10L), eq(1), any(ProductImageRequest.class)))
                .thenReturn(ProductImageResponse.builder()
                        .id(10L).imageUrl("https://example.com/updated.jpg").build());

        mockMvc.perform(put("/api/v1/products/100/images/10")
                        .param("expectedProductVersion", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageUrl":"https://example.com/updated.jpg",
                                  "displayOrder":2,
                                  "isPrimary":1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void deleteProductImageValidReturns204() throws Exception {
        mockMvc.perform(delete("/api/v1/products/100/images/10")
                        .param("expectedProductVersion", "1"))
                .andExpect(status().isNoContent());
    }
}
