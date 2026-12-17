package com.shoppingcart.product.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for Cloudinary image storage.
 *
 * @param cloudName Cloudinary cloud name
 * @param apiKey    Cloudinary API key
 * @param apiSecret Cloudinary API secret
 */
@ConfigurationProperties(prefix = "cloudinary")
public record CloudinaryProperties(
        String cloudName,
        String apiKey,
        String apiSecret
) {
}
