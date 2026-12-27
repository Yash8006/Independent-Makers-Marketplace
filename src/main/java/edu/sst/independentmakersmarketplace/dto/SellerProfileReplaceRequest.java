package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record SellerProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String shopName,
        @NotBlank @Email @Size(min = 1, max = 254) String email,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags
) {
    public SellerProfileReplaceRequest {
        if (shopName != null) {
            shopName = shopName.strip();
        }
        if (email != null) {
            email = email.strip();
        }
        if (description != null) {
            description = description.strip();
        }
        if (tags != null) {
            tags = tags.stream().map(tag -> tag == null ? null : tag.strip()).toList();
        }
    }
}
