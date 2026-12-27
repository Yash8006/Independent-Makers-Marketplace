package edu.sst.independentmakersmarketplace.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record ProductPageResponse(
        List<ProductResponse> content, int page, int size, long totalElements,
        int totalPages, boolean first, boolean last
) {
    public ProductPageResponse(Page<ProductResponse> results) {
        this(results.getContent(), results.getNumber(), results.getSize(), results.getTotalElements(),
                results.getTotalPages(), results.getTotalElements() == 0 || results.isFirst(), results.isLast());
    }
}
