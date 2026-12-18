package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.*;

import java.util.Set;

public record SellerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 255) String shopName,
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Email @Size(max = 255) String email,
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 2000) String description,
        Set<@NotBlank @Size(max = 80) String> tags
) {
}
