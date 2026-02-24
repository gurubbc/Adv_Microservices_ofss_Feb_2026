package com.ofss.productservice.service;

import com.ofss.productservice.model.Product;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * ProductService provides an in-memory CRUD implementation.
 *
 * In a real application, this would delegate to a JPA repository
 * backed by a relational database (e.g., Oracle DB, PostgreSQL).
 *
 * Key learning: the service layer decouples business logic from
 * the HTTP layer (controller), making it independently testable.
 */
@Service
public class ProductService {

    // Thread-safe map simulating a database table
    private final Map<Long, Product> productStore = new ConcurrentHashMap<>();

    // Auto-incrementing ID generator (simulates DB sequence)
    private final AtomicLong idSequence = new AtomicLong(1);

    public ProductService() {
        // Seed with sample products so the API is usable out of the box
        save(Product.builder()
                .name("Core Banking Suite")
                .description("End-to-end core banking solution for retail banks")
                .price(250000.00)
                .build());

        save(Product.builder()
                .name("Lending Cloud")
                .description("Loan origination and management platform")
                .price(180000.00)
                .build());

        save(Product.builder()
                .name("Risk Analytics Engine")
                .description("Real-time risk scoring and portfolio analytics")
                .price(320000.00)
                .build());
    }

    /**
     * Retrieves all products.
     *
     * @return list of all products in the store
     */
    public List<Product> findAll() {
        return new ArrayList<>(productStore.values());
    }

    /**
     * Retrieves a product by its ID.
     *
     * @param id product identifier
     * @return Optional containing the product, or empty if not found
     */
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(productStore.get(id));
    }

    /**
     * Creates or updates a product.
     * If the product has no ID, a new ID is assigned (create).
     * If it already has an ID, the existing entry is replaced (update).
     *
     * @param product the product to persist
     * @return the saved product with its assigned ID
     */
    public Product save(Product product) {
        if (product.getId() == null) {
            product.setId(idSequence.getAndIncrement());
        }
        productStore.put(product.getId(), product);
        return product;
    }

    /**
     * Deletes a product by ID.
     *
     * @param id product identifier
     * @return true if the product was found and deleted, false otherwise
     */
    public boolean deleteById(Long id) {
        return productStore.remove(id) != null;
    }
}
