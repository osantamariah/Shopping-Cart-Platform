# Import Export Library

A generic, extensible CSV/JSONL import-export library for business entities in the Shopping Cart Platform.

## Features

- **Multi-format support**: CSV and JSONL (extensible via SPI)
- **Streaming processing**: Memory-efficient parsing for large files
- **Two-phase import**: Validate → Commit (user-friendly UX)
- **Declarative configuration**: Map CSV/JSON columns to entity fields
- **Reference resolution**: Resolve foreign keys (e.g., category slug → ID)
- **Validation rules**: Built-in validators + custom rules
- **Duplicate detection**: In-memory detection within file
- **Batch transactions**: Configurable batch size for database operations
- **Streaming export**: Write directly to HTTP response without materializing in memory

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
                    ImportExportService
                         │
        ┌────────────────┼────────────────┐
        ▼                ▼                ▼
   ┌─────────┐      ┌─────────┐      ┌─────────┐
   │   CSV   │      │  JSONL  │      │  XLSX   │  (future)
   │Provider │      │Provider │      │Provider │
   └─────────┘      └─────────┘      └─────────┘
        │                │                │
        └────────────────┼────────────────┘
                         ▼
              ┌─────────────────────┐
              │ Entity Configuration │
              │  (per business type) │
              └─────────────────────┘
```

## Module Structure

```
import-export-lib/
├── api/                    # Public API interfaces
│   ├── ImportService.java
│   ├── ExportService.java
│   ├── ImportFormat.java
│   ├── ExportFormat.java
│   ├── CsvDelimiter.java
│   ├── ImportOptions.java
│   ├── ExportOptions.java
│   ├── ImportResult.java
│   └── ExportResult.java
├── spi/                    # Service Provider Interface
│   ├── ImportFormatProvider.java
│   └── ExportFormatProvider.java
├── csv/                    # CSV implementation
│   ├── CsvImportFormatProvider.java
│   └── CsvExportFormatProvider.java
├── jsonl/                  # JSONL implementation
│   ├── JsonlImportFormatProvider.java
│   └── JsonlExportFormatProvider.java
├── config/                 # Entity configuration
│   ├── EntityImportConfig.java
│   ├── EntityExportConfig.java
│   ├── ColumnMapping.java
│   └── ImportExportLibConfig.java
├── validation/             # Validation utilities
│   ├── ImportValidator.java
│   ├── ValidationRule.java
│   └── DuplicateDetector.java
├── exception/              # Custom exceptions
│   ├── ImportException.java
│   ├── ExportException.java
│   └── FormatNotSupportedException.java
└── util/                   # Utilities
    └── CsvUtils.java
```

## Quick Start

### 1. Add Dependency

```xml
<dependency>
    <groupId>com.shoppingcart</groupId>
    <artifactId>import-export-lib</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 2. Create Entity Import Configuration

```java
@Component
public class ProductCsvConfig implements EntityImportConfig<ProductImportDto>, 
                                          EntityExportConfig<ProductExportDto, Product> {

    @Override
    public String getEntityName() {
        return "product";
    }

    @Override
    public List<ColumnMapping> getColumnMappings() {
        return List.of(
            ColumnMapping.simple("Product Name", "name", true),
            ColumnMapping.simple("Category", "categorySlug", true),
            ColumnMapping.withParser("Price", "price", true, 
                value -> new BigDecimal(value)),
            ColumnMapping.simple("Currency", "currency", true),
            ColumnMapping.simple("Status", "status", true)
        );
    }

    @Override
    public String getUniqueKey() {
        return "name";  // Upsert by product name
    }

    @Override
    public ProductImportDto resolveReferences(ProductImportDto dto) {
        // Resolve category slug to ID
        Category category = categoryRepository.findBySlug(dto.getCategorySlug())
            .orElseThrow(() -> new IllegalArgumentException("Category not found: " + dto.getCategorySlug()));
        dto.setCategoryId(category.getId());
        return dto;
    }

    @Override
    public List<ValidationRule<ProductImportDto>> getValidationRules() {
        return List.of(
            ImportValidator.rule()
                .field("name")
                .notBlank("Product name is required")
                .build(),
            ImportValidator.rule()
                .field("price")
                .predicate(v -> v != null && ((BigDecimal)v).compareTo(BigDecimal.ZERO) >= 0)
                .message("Price must be >= 0")
                .build()
        );
    }

    @Override
    public ProductImportDto upsert(ProductImportDto dto) {
        return productRepository.findByName(dto.getName())
            .map(existing -> {
                // Update existing
                existing.setPrice(dto.getPrice());
                existing.setCategoryId(dto.getCategoryId());
                return productRepository.save(existing);
            })
            .orElseGet(() -> productRepository.save(dto.toEntity()));
    }

    // Export config
    @Override
    public ProductExportDto toExportDto(Product entity) {
        return ProductExportDto.builder()
            .name(entity.getName())
            .category(entity.getCategory().getName())  // Export name, not ID
            .price(entity.getPrice())
            .currency(entity.getCurrency())
            .status(entity.getStatus())
            .build();
    }

    @Override
    public Stream<Product> getEntities(ExportOptions options) {
        return productRepository.findAllStream(PageRequest.of(0, options.pageSize()));
    }
}
```

### 3. Create Controller Endpoints

```java
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductImportExportController {

    private final ImportExportService importExportService;
    private final ProductCsvConfig productConfig;

    @PostMapping("/import/validate")
    public ResponseEntity<ImportResult> validateImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String delimiter) {
        
        ImportOptions options = ImportOptions.builder()
            .format(ImportFormat.CSV)
            .delimiter(parseDelimiter(delimiter))
            .validateOnly(true)
            .build();

        ImportResult result = importExportService.validate(
            file.getInputStream(), productConfig, options);
        
        return ResponseEntity.ok(result);
    }

    @PostMapping("/import/commit")
    public ResponseEntity<ImportResult> commitImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String delimiter) {
        
        ImportOptions options = ImportOptions.builder()
            .format(ImportFormat.CSV)
            .delimiter(parseDelimiter(delimiter))
            .atomic(false)  // Batch commit
            .build();

        ImportResult result = importExportService.importData(
            file.getInputStream(), productConfig, options);
        
        return ResponseEntity.ok(result);
    }

    @GetMapping("/export")
    public void exportProducts(HttpServletResponse response,
                               @RequestParam(required = false) String format,
                               @RequestParam(required = false) String delimiter) {
        
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", 
            "attachment; filename=products.csv");

        ExportOptions options = ExportOptions.builder()
            .format(parseFormat(format))
            .delimiter(parseDelimiter(delimiter))
            .build();

        importExportService.export(response.getOutputStream(), productConfig, options);
    }
}
```

## Import Flow (Two-Phase)

```
1. User uploads file via UI
       │
       ▼
2. POST /import/validate
   → Backend parses, validates, resolves references
   → Returns: { valid: true, errors: [], preview: [...] }
       │
       ▼
3. Frontend shows preview, enables "Import" button
       │
       ▼
4. User clicks "Import" → POST /import/commit (same file)
   → Backend re-parses, imports in batches
   → Returns: { valid: true, totalRows: 100, validRows: 100 }
```

## Configuration Options

### ImportOptions

| Option | Default | Description |
|--------|---------|-------------|
| format | CSV | ImportFormat.CSV or JSONL |
| delimiter | COMMA | COMMA, SEMICOLON, TAB, PIPE |
| encoding | UTF-8 | Character encoding |
| withBom | false | Add UTF-8 BOM for Excel |
| maxRows | 50000 | Maximum rows to process |
| atomic | false | Single transaction vs batch commit |
| validateOnly | false | Validation only mode |

### ExportOptions

| Option | Default | Description |
|--------|---------|-------------|
| format | CSV | ExportFormat.CSV or JSONL |
| delimiter | COMMA | COMMA, SEMICOLON, TAB, PIPE |
| encoding | UTF-8 | Character encoding |
| withBom | false | Add UTF-8 BOM for Excel |
| includeHeader | true | Include header row |
| pageSize | 500 | Rows per database page |

## Adding New Formats

1. Implement `ImportFormatProvider` and/or `ExportFormatProvider`
2. Register as Spring `@Component`
3. Add format to `ImportFormat`/`ExportFormat` enums
4. No changes to existing code required

Example for Excel (future):
```java
@Component
public class XlsxImportFormatProvider implements ImportFormatProvider {
    @Override public ImportFormat getFormat() { return ImportFormat.XLSX; }
    @Override public Set<String> getSupportedExtensions() { return Set.of("xlsx"); }
    // ... implement parseAndValidate, parseAndImport
}
```

## Validation Rules

Built-in rule builders:
```java
ImportValidator.rule()
    .field("email")
    .notBlank("Email is required")
    .pattern("^[^@]+@[^@]+\\.[^@]+$", "Invalid email format")
    .build();

ImportValidator.rule()
    .field("age")
    .predicate(v -> v instanceof Number n && n.intValue() >= 18)
    .message("Must be 18 or older")
    .build();
```

## CSV Handling

- **RFC 4180 compliant** via Apache Commons CSV
- **Auto-delimiter detection** (comma, semicolon, tab, pipe)
- **Proper escaping**: Fields with commas/quotes/newlines are quoted
- **UTF-8 encoding** with optional BOM for Excel compatibility
- **Streaming**: Processes row-by-row, constant memory

## Error Handling

ImportResult contains detailed errors:
```json
{
  "valid": false,
  "totalRows": 100,
  "validRows": 95,
  "errorRows": 5,
  "errors": [
    {"row": 5, "field": "price", "message": "Price must be >= 0", "rawValue": "-10"},
    {"row": 10, "field": "category", "message": "Category not found: Electronics", "rawValue": "Electronics"}
  ],
  "preview": [...],
  "detectedDelimiter": "COMMA",
  "encoding": "UTF-8"
}
```

## Thread Safety

- All services are **stateless singletons**
- `DuplicateDetector` uses `ConcurrentHashMap` for thread-safe duplicate tracking
- No mutable shared state
- Safe for concurrent requests

## Testing

```java
@SpringBootTest
class ProductImportTest {

    @Autowired ImportExportService importExportService;
    @Autowired ProductCsvConfig productConfig;

    @Test
    void shouldImportValidCsv() {
        String csv = "Product Name,Category,Price,Currency,Status\n" +
                     "Laptop,Electronics,999.99,USD,ACTIVE";
        
        ImportResult result = importExportService.importData(
            new ByteArrayInputStream(csv.getBytes()),
            productConfig,
            ImportOptions.defaults()
        );

        assertTrue(result.valid());
        assertEquals(1, result.validRows());
    }
}
```