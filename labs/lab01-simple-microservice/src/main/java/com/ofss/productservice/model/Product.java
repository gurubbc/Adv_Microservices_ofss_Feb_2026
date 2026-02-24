package com.ofss.productservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Product domain model.
 *
 * Lombok annotations generate boilerplate:
 *  - @Data       : getters, setters, toString, equals, hashCode
 *  - @Builder    : fluent builder pattern
 *  - @NoArgsConstructor / @AllArgsConstructor : constructors
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    /** Unique identifier for the product */
    private Long id;

    /** Short product name (e.g., "Core Banking Suite") */
    private String name;

    /** Detailed description of the product */
    private String description;

    /** Price in USD */
    private Double price;
}
