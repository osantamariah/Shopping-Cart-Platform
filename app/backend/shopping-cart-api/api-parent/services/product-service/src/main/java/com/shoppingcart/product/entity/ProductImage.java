package com.shoppingcart.product.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "PRODUCT_IMAGES",
        indexes = @Index(name = "IX_PRODUCT_IMAGES_PRODUCT", columnList = "PRODUCT_ID"))
@NoArgsConstructor
@Getter
@Setter
public class ProductImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PRODUCT_ID", nullable = false,
            foreignKey = @ForeignKey(name = "FK_PRODUCT_IMAGES_PRODUCT"))
    private Product product;

    @Column(name = "IMAGE_URL", nullable = false, length = 1000)
    private String imageUrl;

    @Column(name = "PUBLIC_ID", length = 500)
    private String publicId;

    @Column(name = "ALT_TEXT")
    private String altText;

    @Column(name = "DISPLAY_ORDER", nullable = false, precision = 5)
    @ColumnDefault("1")
    private Integer displayOrder = 1;

    @Column(name = "IS_PRIMARY", nullable = false, precision = 1)
    @ColumnDefault("0")
    private Integer isPrimary = 0;

    @CreationTimestamp
    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ProductImage productImage)) {
            return false;
        }
        return id != null && id.equals(productImage.getId());
    }

    @Override
    public int hashCode() {
        return ProductImage.class.hashCode();
    }
}
