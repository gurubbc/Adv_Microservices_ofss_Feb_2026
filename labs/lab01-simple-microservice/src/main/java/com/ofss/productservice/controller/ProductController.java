package com.ofss.productservice.controller;

import com.ofss.productservice.model.Product;
import com.ofss.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ProductController exposes a RESTful API for managing products.
 *
 * Base path: /api/products
 *
 * Endpoints:
 *  GET    /api/products        - list all products
 *  GET    /api/products/{id}   - get product by ID
 *  POST   /api/products        - create a new product
 *  PUT    /api/products/{id}   - update an existing product
 *  DELETE /api/products/{id}   - delete a product
 *
 * @RequiredArgsConstructor (Lombok) injects ProductService via constructor.
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * GET /api/products
     * Returns all products. Always returns HTTP 200.
     */
    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        return ResponseEntity.ok(productService.findAll());
    }

    /**
     * GET /api/products/{id}
     * Returns a single product by ID, or HTTP 404 if not found.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable Long id) {
        return productService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/products
     * Creates a new product. Returns HTTP 201 with the created resource.
     *
     * Request body example:
     * {
     *   "name": "Payment Hub",
     *   "description": "Unified payment processing platform",
     *   "price": 150000.00
     * }
     */
    @PostMapping
    public ResponseEntity<Product> createProduct(@RequestBody Product product) {
        // Clear any ID supplied by the client to let the service assign one
        product.setId(null);
        Product saved = productService.save(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /**
     * PUT /api/products/{id}
     * Updates an existing product. Returns HTTP 200 on success, 404 if not found.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable Long id,
            @RequestBody Product product) {

        return productService.findById(id)
                .map(existing -> {
                    product.setId(id); // ensure the ID matches the URL
                    return ResponseEntity.ok(productService.save(product));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DELETE /api/products/{id}
     * Deletes a product. Returns HTTP 204 on success, 404 if not found.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        if (productService.deleteById(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
