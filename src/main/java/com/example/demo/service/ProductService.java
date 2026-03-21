package com.example.demo.service;

import com.example.demo.dto.ProductRequest;
import com.example.demo.dto.ProductResponse;
import com.example.demo.entity.Product;
import com.example.demo.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final StorageService storageService;

    @Transactional
    public ProductResponse createProduct(ProductRequest request, List<MultipartFile> images) {
        List<String> imageUrls = uploadImages(images);

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stock(request.getStock())
                .category(request.getCategory())
                .imageUrls(imageUrls)
                .build();

        return toResponse(productRepository.save(product));
    }

    public Page<ProductResponse> getAllProducts(String category, String search, Pageable pageable) {
        if (category != null && !category.isBlank()) {
            return productRepository.findByCategory(category, pageable).map(this::toResponse);
        }
        if (search != null && !search.isBlank()) {
            return productRepository.findByNameContainingIgnoreCase(search, pageable).map(this::toResponse);
        }
        return productRepository.findAll(pageable).map(this::toResponse);
    }

    public ProductResponse getProductById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public ProductResponse updateProduct(UUID id, ProductRequest request, List<MultipartFile> images) {
        Product product = findOrThrow(id);

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setCategory(request.getCategory());

        // Upload and append new images if provided
        if (images != null && !images.isEmpty()) {
            List<String> newImageUrls = uploadImages(images);
            product.getImageUrls().addAll(newImageUrls);
        }

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(UUID id) {
        Product product = findOrThrow(id);
        // Delete all images from storage
        product.getImageUrls().forEach(storageService::deleteImage);
        productRepository.delete(product);
    }

    @Transactional
    public ProductResponse deleteProductImage(UUID id, int imageIndex) {
        Product product = findOrThrow(id);
        List<String> imageUrls = product.getImageUrls();

        if (imageIndex < 0 || imageIndex >= imageUrls.size()) {
            throw new IllegalArgumentException("Image index out of bounds");
        }

        String imageUrl = imageUrls.remove(imageIndex);
        storageService.deleteImage(imageUrl);

        return toResponse(productRepository.save(product));
    }

    // --- Helpers ---

    private List<String> uploadImages(List<MultipartFile> images) {
        List<String> urls = new ArrayList<>();
        if (images != null) {
            for (MultipartFile image : images) {
                if (!image.isEmpty()) {
                    urls.add(storageService.uploadImage(image, "products"));
                }
            }
        }
        return urls;
    }

    private Product findOrThrow(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + id));
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .category(product.getCategory())
                .imageUrls(product.getImageUrls())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
