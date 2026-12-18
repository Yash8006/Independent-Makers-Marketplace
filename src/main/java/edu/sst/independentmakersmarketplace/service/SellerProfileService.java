package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.*;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@Transactional(readOnly = true)
public class SellerProfileService {
    private final SellerProfileRepository profiles;

    public SellerProfileService(SellerProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        return save(new SellerProfile(), request.shopName(), request.email(), request.description(), request.tags());
    }

    public List<SellerProfileResponse> findAll() {
        return profiles.findAll().stream().map(this::toResponse).toList();
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(requireProfile(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        return save(requireProfile(id), request.shopName(), request.email(), request.description(), request.tags());
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = requireProfile(id);
        return save(profile,
                request.shopName() == null ? profile.getShopName() : request.shopName(),
                request.email() == null ? profile.getEmail() : request.email(),
                request.description() == null ? profile.getDescription() : request.description(),
                request.tags() == null ? Set.copyOf(profile.getTags()) : request.tags());
    }

    public List<SellerProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(tag).stream().map(this::toResponse).toList();
    }

    private SellerProfile requireProfile(Long id) {
        return profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Seller profile not found"));
    }

    private SellerProfileResponse save(SellerProfile profile, String shopName, String email, String description, Set<String> tags) {
        String contact = email.strip().toLowerCase(Locale.ROOT);
        boolean taken = profiles.findByEmailIgnoreCase(contact)
                .filter(other -> !other.getId().equals(profile.getId()))
                .isPresent();
        if (taken) {
            throw new ResponseStatusException(CONFLICT, "Email already in use");
        }

        profile.setShopName(shopName.strip());
        profile.setEmail(contact);
        profile.setDescription(description.strip());
        profile.setTags(tags);
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            // Concurrent requests can pass the email check before either commits.
            throw new ResponseStatusException(CONFLICT, "Email already in use", ex);
        }
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getEmail(),
                profile.getDescription(), Set.copyOf(profile.getTags()));
    }
}
