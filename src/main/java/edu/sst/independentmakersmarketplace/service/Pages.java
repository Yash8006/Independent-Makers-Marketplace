package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.function.Function;

final class Pages {
    private Pages() {
    }

    static <T> Page<T> byId(int page, int size, Function<Pageable, Page<T>> query) {
        if (page < 0) {
            throw new InvalidRequestException("page", "Page must be nonnegative");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("size", "Size must be between 1 and 100");
        }
        PageRequest request = PageRequest.of(page, size, Sort.by("id"));
        if (request.getOffset() > Integer.MAX_VALUE) {
            // JPA offsets are ints. Get the same filtered total without overflowing the offset.
            long total = query.apply(PageRequest.of(0, 1, request.getSort())).getTotalElements();
            if (request.getOffset() < total) {
                throw new InvalidRequestException("page", "Page exceeds the supported query offset");
            }
            return new PageImpl<>(List.of(), request, total);
        }
        return query.apply(request);
    }
}
