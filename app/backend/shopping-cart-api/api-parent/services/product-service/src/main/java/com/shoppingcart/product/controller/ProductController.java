package com.shoppingcart.product.controller;

import com.shoppingcart.importexport.exports.api.ExportFormat;
import com.shoppingcart.importexport.exports.api.ExportOptions;
import com.shoppingcart.importexport.exports.api.ExportService;
import com.shoppingcart.importexport.imports.api.ImportFormat;
import com.shoppingcart.importexport.imports.api.ImportOptions;
import com.shoppingcart.importexport.imports.api.ImportResult;
import com.shoppingcart.importexport.imports.api.ImportService;
import com.shoppingcart.importexport.shared.CsvDelimiter;
import com.shoppingcart.product.config.ProductCsvConfig;
import com.shoppingcart.product.dto.CreateProductRequest;
import com.shoppingcart.product.dto.PageResponse;
import com.shoppingcart.product.dto.ProductFilter;
import com.shoppingcart.product.dto.ProductResponse;
import com.shoppingcart.product.dto.ProductSummaryResponse;
import com.shoppingcart.product.dto.UpdateProductRequest;
import com.shoppingcart.product.service.ProductService;
import com.shoppingcart.product.util.ResponseUtils;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static com.shoppingcart.product.constants.ProductConstants.*;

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
        return ResponseEntity.created(ResponseUtils.setLocationURI(created.getId())).body(created);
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

    @PostMapping("/import/validate")
    public ResponseEntity<ImportResult> validateImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String delimiter,
            @RequestParam(required = false, defaultValue = "CSV") String format) throws IOException {

        ImportOptions options =
                importOptions(ImportFormat.valueOf(format.toUpperCase()), delimiter, true);

        ImportResult result = importService.validate(
                file.getResource().getInputStream(), productCsvConfig, options);

        return ResponseEntity.ok(result);
    }

    @PostMapping("/import/commit")
    public ResponseEntity<ImportResult> commitImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String delimiter,
            @RequestParam(required = false, defaultValue = "CSV") String format) throws IOException {

        ImportOptions options =
                importOptions(ImportFormat.valueOf(format.toUpperCase()), delimiter, false);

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
        configureResponse(response, exportFormat);
        ExportOptions options = exportOptions(exportFormat, delimiter);
        exportService.export(response.getOutputStream(), productCsvConfig, options);
    }

    private ImportOptions importOptions(ImportFormat format, String delimiter, boolean validateOnly) {
        return ImportOptions.builder()
                .format(format)
                .delimiter(parseDelimiter(delimiter))
                .validateOnly(validateOnly)
                .atomic(!validateOnly)
                .build();
    }

    private ExportOptions exportOptions(ExportFormat format, String delimiter) {
        return ExportOptions.builder()
                .format(format)
                .delimiter(parseDelimiter(delimiter))
                .build();
    }

    private void configureResponse(HttpServletResponse response, ExportFormat format) {
        if (format == ExportFormat.CSV) {
            response.setContentType(CONTENT_TYPE_CSV);
            response.setHeader(HEADER_CONTENT_DISPOSITION, ATTACHMENT_CSV);
        } else {
            response.setContentType(CONTENT_TYPE_JSONL);
            response.setHeader(HEADER_CONTENT_DISPOSITION, ATTACHMENT_JSONL);
        }
    }

    private CsvDelimiter parseDelimiter(String delimiter) {
        if (delimiter == null || delimiter.isBlank()) {
            return CsvDelimiter.COMMA;
        }
        return switch (delimiter.toUpperCase()) {
            case DELIMITER_SEMICOLON, CHAR_SEMICOLON -> CsvDelimiter.SEMICOLON;
            case DELIMITER_TAB -> CsvDelimiter.TAB;
            case DELIMITER_PIPE, CHAR_PIPE -> CsvDelimiter.PIPE;
            default -> CsvDelimiter.COMMA;
        };
    }
}
