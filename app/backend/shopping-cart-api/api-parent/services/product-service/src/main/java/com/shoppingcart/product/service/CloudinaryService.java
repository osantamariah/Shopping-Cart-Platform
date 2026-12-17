package com.shoppingcart.product.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.shoppingcart.product.exception.StorageException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public void rename(String fromPublicId, String toPublicId) {
        try {
            cloudinary.uploader().rename(fromPublicId, toPublicId, ObjectUtils.emptyMap());
        } catch (IOException e) {
            throw new StorageException("Failed to rename image in Cloudinary: " + fromPublicId, e);
        }
    }

    public String buildUrl(String publicId) {
        return cloudinary.url().secure(true).generate(publicId);
    }

    public void delete(String publicId) {
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (IOException e) {
            throw new StorageException("Failed to delete image from Cloudinary: " + publicId, e);
        }
    }

    public Map<String, Object> upload(byte[] file, String folder, String publicId) {
        try {
            Map<?, ?> rawResult = cloudinary.uploader().upload(file, ObjectUtils.asMap(
                    "folder", folder,
                    "public_id", publicId,
                    "overwrite", true,
                    "resource_type", "image"
            ));
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : rawResult.entrySet()) {
                if (entry.getKey() != null) {
                    result.put(entry.getKey().toString(), entry.getValue());
                }
            }
            return result;
        } catch (IOException e) {
            throw new StorageException("Failed to upload image to Cloudinary", e);
        }
    }
}