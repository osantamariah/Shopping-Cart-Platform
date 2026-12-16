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
- **Streaming export**: Write directly to output stream without materializing in memory

## Module Structure

```
import-export-lib/
├── pom.xml
├── README.md
└── src/main/java/com/shoppingcart/importexport/
    ├── shared/
    │   ├── ColumnMapping.java
    │   ├── CsvDelimiter.java
    │   ├── CsvUtils.java
    │   └── FormatNotSupportedException.java
    ├── imports/
    │   ├── api/
    │   │   ├── ImportFormat.java
    │   │   ├── ImportOptions.java
    │   │   ├── ImportResult.java
    │   │   ├── ImportService.java
    │   │   └── ImportServiceImpl.java
    │   ├── config/
    │   │   ├── EntityImportConfig.java
    │   │   └── ImportLibConfig.java
    │   ├── exception/
    │   │   └── ImportException.java
    │   ├── spi/
    │   │   └── ImportFormatProvider.java
    │   ├── validation/
    │   │   ├── DuplicateDetector.java
    │   │   ├── ImportValidator.java
    │   │   └── ValidationRule.java
    │   └── formats/
    │       ├── csv/
    │       │   └── CsvImportFormatProvider.java
    │       └── jsonl/
    │           └── JsonlImportFormatProvider.java
    └── exports/
        ├── api/
        │   ├── ExportFormat.java
        │   ├── ExportOptions.java
        │   ├── ExportResult.java
        │   └── ExportService.java
        ├── config/
        │   ├── EntityExportConfig.java
        │   └── ExportLibConfig.java
        ├── exception/
        │   └── ExportException.java
        ├── spi/
        │   └── ExportFormatProvider.java
        └── formats/
            ├── csv/
            │   └── CsvExportFormatProvider.java
            └── jsonl/
                └── JsonlExportFormatProvider.java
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
public class ProductCsvConfig implements EntityImportConfig, EntityExportConfig<Product> {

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
        return "name";
    }

    @Override
    public Map<String, Object> resolveReferences(Map<String, Object> row) {
        String slug = (String) row.get("categorySlug");
        Category category = categoryRepository.findBySlug(slug)
            .orElseThrow(() -> new IllegalArgumentException("Category not found: " + slug));
        row.put("categoryId", category.getId());
        return row;
    }

    @Override
    public List<ValidationRule<?>> getValidationRules() {
        return List.of(
            ImportValidator.rule()
                .field("name")
                .notBlank("Product name is required")
                .build(),
            ImportValidator.rule()
                .field("price")
                .predicate(v -> v instanceof BigDecimal b && b.compareTo(BigDecimal.ZERO) >= 0)
                .message("Price must be >= 0")
                .build()
        );
    }

    @Override
    public void upsert(Map<String, Object> row) {
        String name = (String) row.get("name");
        Long categoryId = (Long) row.get("categoryId");
        BigDecimal price = (BigDecimal) row.get("price");
        String currency = (String) row.get("currency");
        String status = (String) row.get("status");

        productRepository.findByName(name)
            .map(existing -> {
                existing.setCategory(categoryRepository.getReferenceById(categoryId));
                existing.setPrice(price);
                existing.setCurrency(currency);
                existing.setStatus(ProductStatus.valueOf(status));
                return productRepository.saveAndFlush(existing);
            })
            .orElseGet(() -> {
                Category category = categoryRepository.getReferenceById(categoryId);
                Product product = new Product();
                product.setName(name);
                product.setCategory(category);
                product.setPrice(price);
                product.setCurrency(currency);
                product.setStatus(ProductStatus.valueOf(status));
                return productRepository.saveAndFlush(product);
            });
    }

    // Export config
    @Override
    public Map<String, Object> toExportMap(Product entity) {
        return Map.of(
            "name", entity.getName(),
            "category", entity.getCategory().getName(),
            "price", entity.getPrice(),
            "currency", entity.getCurrency(),
            "status", entity.getStatus()
        );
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

    private final ImportService importService;
    private final ExportService exportService;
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

        ImportResult result = importService.validate(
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
            .atomic(false)
            .build();

        ImportResult result = importService.importData(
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

        exportService.export(response.getOutputStream(), productConfig, options);
    }
}
```

## Import Flow (Two-Phase)

```
1. User uploads file via UI
   │
   ▼
2. POST /import/validate
   → ImportService.validate() parses, validates, resolves references
   → Returns: { valid: true, errors: [], preview: [...] }
   │
   ▼
3. Frontend shows preview, enables "Import" button
   │
   ▼
4. User clicks "Import" → POST /import/commit (same file)
   → ImportService.importData() re-parses, imports in batches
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

### Supported Formats

| Format | Import | Export | Extensions |
|--------|--------|--------|------------|
| CSV | Yes | Yes | .csv |
| JSONL | Yes | Yes | .jsonl |

XLSX is not currently supported. `ImportFormat` and `ExportFormat` enums contain only `CSV` and `JSONL`.

## Adding New Formats

1. Implement `ImportFormatProvider` and/or `ExportFormatProvider`
2. Register as a Spring `@Bean` in a `@Configuration` class (see `ImportLibConfig` / `ExportLibConfig`)
3. Add the format to the `ImportFormat` / `ExportFormat` enum if needed
4. No changes to existing service code required

Example:
```java
@Component
public class XlsxImportFormatProvider implements ImportFormatProvider {
    @Override public ImportFormat getFormat() { return ImportFormat.XLSX; }
    @Override public Set<String> getSupportedExtensions() { return Set.of("xlsx"); }
    // implement parseAndValidate, parseAndImport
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

ExportResult:
```json
{
  "totalRows": 1000,
  "exportedRows": 1000,
  "format": "CSV",
  "delimiter": "COMMA",
  "encoding": "UTF-8"
}
```

## Thread Safety

- All services are **stateless singletons**
- `DuplicateDetector` uses `ConcurrentHashMap.newKeySet()` for thread-safe duplicate tracking
- No mutable shared state
- Safe for concurrent requests

## Build

Maven module. Build from the parent:

```bash
mvn -pl api-parent/libraries/import-export-lib install
```

## Testing

Unit tests cover CSV/JSONL format providers, import/export services, validation, duplicate detection, column mapping, and delimiter detection. Run tests with:

```bash
mvn -pl api-parent/libraries/import-export-lib test
```

## Code Coverage (Jacoco)

JaCoCo generates bytecode coverage reports. Run tests and generate the report:

```bash
mvn -pl api-parent/libraries/import-export-lib verify
```

Or generate only the report after tests have run:

```bash
mvn -pl api-parent/libraries/import-export-lib jacoco:report
```

Reports:

- HTML: `api-parent/libraries/import-export-lib/target/site/jacoco/index.html`
- XML (CI): `api-parent/libraries/import-export-lib/target/site/jacoco/jacoco.xml`

Coverage is report-only; no thresholds are enforced. The goal is 100% coverage where possible.
