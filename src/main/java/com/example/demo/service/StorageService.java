package com.example.demo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    @Value("${supabase.url}")
    private String supabaseUrl;

    @Value("${supabase.key}")
    private String supabaseKey;

    @Value("${supabase.bucket}")
    private String bucket;

    private final RestTemplate restTemplate;

    /**
     * Uploads an image to Supabase Storage and returns the public URL.
     * Node equivalent: multer + s3.upload()
     */
    public String uploadImage(MultipartFile file, String folder) {
        try {
            String extension = getExtension(file.getOriginalFilename());
            String fileName = folder + "/" + UUID.randomUUID() + "." + extension;

            String uploadUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + fileName;

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + supabaseKey);
            headers.setContentType(MediaType.parseMediaType(file.getContentType()));

            HttpEntity<byte[]> entity = new HttpEntity<>(file.getBytes(), headers);

            restTemplate.exchange(uploadUrl, HttpMethod.POST, entity, String.class);

            // Return the public URL
            return supabaseUrl + "/storage/v1/object/public/" + bucket + "/" + fileName;

        } catch (IOException e) {
            log.error("Failed to upload image: {}", e.getMessage());
            throw new RuntimeException("Image upload failed: " + e.getMessage());
        }
    }

    /**
     * Deletes an image from Supabase Storage by its public URL.
     */
    public void deleteImage(String imageUrl) {
        try {
            String path = imageUrl.substring(imageUrl.indexOf("/object/public/" + bucket + "/")
                    + ("/object/public/" + bucket + "/").length());

            String deleteUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + path;

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + supabaseKey);

            restTemplate.exchange(deleteUrl, HttpMethod.DELETE, new HttpEntity<>(headers), String.class);

        } catch (Exception e) {
            log.warn("Failed to delete image from storage: {}", e.getMessage());
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "jpg";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
