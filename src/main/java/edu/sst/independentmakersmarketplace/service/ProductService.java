package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.*;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.springframework.http.HttpStatus.NOT_FOUND;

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

    public List<ProductResponse> findAll() {
        return products.findAll().stream().map(this::toResponse).toList();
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
                request.tags() == null ? Set.copyOf(product.getTags()) : request.tags(),
                request.ownerId() == null ? product.getOwner().getId() : request.ownerId());
    }

    public List<ProductResponse> searchByTag(String tag) {
        return products.findDistinctByTag(tag).stream().map(this::toResponse).toList();
    }

    public List<ProductResponse> findByOwnerId(Long ownerId) {
        requireOwner(ownerId);
        return products.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private SellerProfile requireOwner(Long ownerId) {
        return profiles.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Seller profile not found"));
    }

    private Product requireProduct(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Product not found"));
    }

    private ProductResponse save(Product product, String name, String description, Set<String> tags, Long ownerId) {
        product.setOwner(requireOwner(ownerId));
        product.setName(name.strip());
        product.setDescription(description.strip());
        product.setTags(tags);
        return toResponse(products.save(product));
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                Set.copyOf(product.getTags()), product.getOwner().getId());
    }
}
