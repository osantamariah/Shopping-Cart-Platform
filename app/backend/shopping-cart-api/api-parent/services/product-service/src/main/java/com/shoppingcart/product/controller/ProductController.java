package com.shoppingcart.product.controller;

import com.shoppingcart.importexport.imports.api.ImportFormat;
import com.shoppingcart.importexport.imports.api.ImportOptions;
import com.shoppingcart.importexport.imports.api.ImportResult;
import com.shoppingcart.importexport.imports.api.ImportService;
import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportService;
import com.shoppingcart.importexport.shared.CsvDelimiter;
import com.shoppingcart.product.config.ProductCsvConfig;
import com.shoppingcart.product.dto.CreateProductRequest;
import com.shoppingcart.product.dto.PageResponse;
import com.shoppingcart.product.dto.ProductFilter;
import com.shoppingcart.product.dto.ProductResponse;
import com.shoppingcart.product.dto.ProductSummaryResponse;
import com.shoppingcart.product.dto.UpdateProductRequest;
import com.shoppingcart.product.service.ProductService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ImportService importService;
    private final ExportService exportService;
    private final ProductCsvConfig productCsvConfig;

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProduct(id));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ProductSummaryResponse>> getAllProducts(
            @Valid @ModelAttribute ProductFilter productFilter,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(productService.findAll(productFilter, pageable));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody CreateProductRequest request) {
        ProductResponse created = productService.createProduct(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateProduct(
            @PathVariable Long id,
            @RequestParam Integer expectedVersion) {
        productService.deactivateProduct(id, expectedVersion);
        return ResponseEntity.noContent().build();
    }

    // ============ IMPORT/EXPORT ENDPOINTS ============

    @PostMapping("/import/validate")
    public ResponseEntity<ImportResult> validateImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String delimiter,
            @RequestParam(required = false, defaultValue = "CSV") String format) throws IOException {

        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.valueOf(format.toUpperCase()))
                .delimiter(parseDelimiter(delimiter))
                .validateOnly(true)
                .build();

        ImportResult result = importService.validate(
                file.getResource().getInputStream(), productCsvConfig, options);

        return ResponseEntity.ok(result);
    }

    @PostMapping("/import/commit")
    public ResponseEntity<ImportResult> commitImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String delimiter,
            @RequestParam(required = false, defaultValue = "CSV") String format) throws IOException {

        ImportOptions options = ImportOptions.builder()
                .format(ImportFormat.valueOf(format.toUpperCase()))
                .delimiter(parseDelimiter(delimiter))
                .atomic(false)
                .build();

        ImportResult result = importService.importData(
                file.getResource().getInputStream(), productCsvConfig, options);

        return ResponseEntity.ok(result);
    }

    @GetMapping("/export")
    public void exportProducts(
            HttpServletResponse response,
            @RequestParam(required = false, defaultValue = "CSV") String format,
            @RequestParam(required = false) String delimiter) throws IOException {

        ExportFormat exportFormat = ExportFormat.valueOf(format.toUpperCase());

        if (exportFormat == ExportFormat.CSV) {
            response.setContentType("text/csv; charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=products.csv");
        } else {
            response.setContentType("application/x-ndjson; charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=products.jsonl");
        }

        ExportOptions options = ExportOptions.builder()
                .format(exportFormat)
                .delimiter(parseDelimiter(delimiter))
                .build();

        exportService.export(response.getOutputStream(), productCsvConfig, options);
    }

    private CsvDelimiter parseDelimiter(String delimiter) {
        if (delimiter == null || delimiter.isBlank()) {
            return CsvDelimiter.COMMA;
        }
        return switch (delimiter.toUpperCase()) {
            case "SEMICOLON", ";" -> CsvDelimiter.SEMICOLON;
            case "TAB", "\\t" -> CsvDelimiter.TAB;
            case "PIPE", "|" -> CsvDelimiter.PIPE;
            default -> CsvDelimiter.COMMA;
        };
    }
}