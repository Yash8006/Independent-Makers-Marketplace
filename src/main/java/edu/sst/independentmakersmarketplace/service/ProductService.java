package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.*;
import edu.sst.independentmakersmarketplace.exception.*;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private final SellerProfileRepository profiles;
    private final ProductRepository products;

    public ProductService(SellerProfileRepository profiles, ProductRepository products) {
        this.profiles = profiles;
        this.products = products;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        return save(new Product(), request.name(), request.description(), request.tags(), request.ownerId());
    }

    public ProductPageResponse findAll(int page, int size) {
        var results = Pages.byId(page, size, pageable -> products.findAll(pageable));
        return new ProductPageResponse(results.map(this::toResponse));
    }

    public ProductResponse findById(Long id) {
        return toResponse(requireProduct(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        return save(requireProduct(id), request.name(), request.description(), request.tags(), request.ownerId());
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = requireProduct(id);
        return save(product,
                request.name() == null ? product.getName() : request.name(),
                request.description() == null ? product.getDescription() : request.description(),
                request.tags() == null ? product.getTags() : request.tags(),
                request.ownerId() == null ? product.getOwner().getId() : request.ownerId());
    }

    public ProductPageResponse searchByTag(String tag, int page, int size) {
        var results = Pages.byId(page, size, pageable -> products.findDistinctByTag(tag, pageable));
        return new ProductPageResponse(results.map(this::toResponse));
    }

    public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
        requireOwner(ownerId);
        var results = Pages.byId(page, size, pageable -> products.findByOwner_Id(ownerId, pageable));
        return new ProductPageResponse(results.map(this::toResponse));
    }

    private SellerProfile requireOwner(Long ownerId) {
        return profiles.findById(ownerId)
                .orElseThrow(() -> new SellerProfileNotFoundException(ownerId));
    }

    private Product requireProduct(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private ProductResponse save(Product product, String name, String description,
            Collection<String> tags, Long ownerId) {
        product.setOwner(requireOwner(ownerId));
        product.setName(name.strip());
        product.setDescription(description.strip());
        product.setTags(new LinkedHashSet<>(tags));
        return toResponse(products.save(product));
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                Set.copyOf(product.getTags()), product.getOwner().getId());
    }
}
