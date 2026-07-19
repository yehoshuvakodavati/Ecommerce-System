package com.commerceflow.product.dto;

import com.commerceflow.product.validation.ValidSlug;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for creating <em>and</em> updating a category.
 *
 * <p>A single DTO covers both operations because every writable field is
 * supplied on either path; the service distinguishes create-vs-update by
 * whether an id is bound on the route.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequest {

    private Long parentId;

    @NotBlank(message = "Category name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    private String name;

    @NotBlank(message = "Slug is required")
    @Size(max = 100, message = "Slug must be at most 100 characters")
    @ValidSlug
    private String slug;

    private String description;
    private String imageUrl;
    @Builder.Default
    private Integer sortOrder = 0;
    @Builder.Default
    private Boolean isActive = true;
}
