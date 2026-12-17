package com.shoppingcart.product.controller;

import com.shoppingcart.importexport.exports.api.ExportService;
import com.shoppingcart.importexport.imports.api.ImportService;
import com.shoppingcart.product.config.ProductCsvConfig;
import com.shoppingcart.product.dto.CreateProductRequest;
import com.shoppingcart.product.dto.ProductResponse;
import com.shoppingcart.product.dto.UpdateProductRequest;
import com.shoppingcart.product.enums.PRODUCT_STATUS;
import com.shoppingcart.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;
    @MockitoBean
    private ImportService importService;
    @MockitoBean
    private ExportService exportService;
    @MockitoBean
    private ProductCsvConfig productCsvConfig;

    @Test
    void getProductExistingReturns200() throws Exception {
        when(productService.getProduct(100L))
                .thenReturn(ProductResponse.builder().id(100L).name("Test Product").build());

        mockMvc.perform(get("/api/v1/products/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("Test Product"));
    }

    @Test
    void createProductValidReturns201AndLocation() throws Exception {
        when(productService.createProduct(any(CreateProductRequest.class)))
                .thenReturn(ProductResponse.builder().id(100L).name("Test Product").build());

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku":"SKU-001",
                                  "name":"Test Product",
                                  "categoryId":1,
                                  "price":99.99,
                                  "currency":"USD",
                                  "status":"ACTIVE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/products/100"))
                .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void createProductInvalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku":"",
                                  "name":"",
                                  "categoryId":0,
                                  "price":-1,
                                  "currency":"usd",
                                  "status":null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateProductValidReturns200() throws Exception {
        when(productService.updateProduct(eq(100L), any(UpdateProductRequest.class)))
                .thenReturn(ProductResponse.builder()
                        .id(100L).name("Updated").status(PRODUCT_STATUS.ACTIVE).build());

        mockMvc.perform(put("/api/v1/products/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku":"SKU-001",
                                  "name":"Updated",
                                  "categoryId":1,
                                  "price":149.99,
                                  "currency":"USD",
                                  "status":"ACTIVE",
                                  "version":1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"));
    }

    @Test
    void deactivateProductValidReturns204() throws Exception {
        mockMvc.perform(delete("/api/v1/products/100").param("expectedVersion", "1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deactivateProductMissingVersionReturns400() throws Exception {
        mockMvc.perform(delete("/api/v1/products/100"))
                .andExpect(status().isBadRequest());
    }
}
