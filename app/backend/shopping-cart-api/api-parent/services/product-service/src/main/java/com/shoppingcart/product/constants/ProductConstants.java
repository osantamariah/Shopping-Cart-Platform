package com.shoppingcart.product.constants;

public final class ProductConstants {

    private ProductConstants() {
    }

    public static final String CONTENT_TYPE_CSV = "text/csv; charset=UTF-8";
    public static final String CONTENT_TYPE_JSONL = "application/x-ndjson; charset=UTF-8";

    public static final String ATTACHMENT_CSV = "attachment; filename=products.csv";
    public static final String ATTACHMENT_JSONL = "attachment; filename=products.jsonl";

    public static final String DELIMITER_SEMICOLON = "SEMICOLON";
    public static final String DELIMITER_TAB = "TAB";
    public static final String DELIMITER_PIPE = "PIPE";

    public static final String CHAR_SEMICOLON = ";";
    public static final String CHAR_PIPE = "|";

    public static final String HEADER_CONTENT_DISPOSITION = "Content-Disposition";
}
