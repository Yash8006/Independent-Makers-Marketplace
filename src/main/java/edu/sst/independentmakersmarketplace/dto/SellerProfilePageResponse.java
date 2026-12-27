package edu.sst.independentmakersmarketplace.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record SellerProfilePageResponse(
        List<SellerProfileResponse> content, int page, int size, long totalElements,
        int totalPages, boolean first, boolean last
) {
    public SellerProfilePageResponse(Page<SellerProfileResponse> results) {
        this(results.getContent(), results.getNumber(), results.getSize(), results.getTotalElements(),
                results.getTotalPages(), results.getTotalElements() == 0 || results.isFirst(), results.isLast());
    }
}
