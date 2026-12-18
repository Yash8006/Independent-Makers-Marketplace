package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.*;

import java.util.Set;

public record ProductPatchRequest(
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 255) String name,
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 2000) String description,
        Set<@NotBlank @Size(max = 80) String> tags,
        @Positive Long ownerId
) {
}
