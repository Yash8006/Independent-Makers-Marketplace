package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.*;
import edu.sst.independentmakersmarketplace.exception.*;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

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

    public SellerProfilePageResponse findAll(int page, int size) {
        var results = Pages.byId(page, size, pageable -> profiles.findAll(pageable));
        return new SellerProfilePageResponse(results.map(this::toResponse));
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
                request.tags() == null ? profile.getTags() : request.tags());
    }

    public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
        var results = Pages.byId(page, size, pageable -> profiles.findDistinctByTag(tag, pageable));
        return new SellerProfilePageResponse(results.map(this::toResponse));
    }

    private SellerProfile requireProfile(Long id) {
        return profiles.findById(id)
                .orElseThrow(() -> new SellerProfileNotFoundException(id));
    }

    private SellerProfileResponse save(SellerProfile profile, String shopName, String email,
            String description, Collection<String> tags) {
        String contact = email.strip().toLowerCase(Locale.ROOT);
        boolean taken = profiles.findByEmailIgnoreCase(contact)
                .filter(other -> !other.getId().equals(profile.getId()))
                .isPresent();
        if (taken) {
            throw new DuplicateSellerProfileEmailException();
        }

        profile.setShopName(shopName.strip());
        profile.setEmail(contact);
        profile.setDescription(description.strip());
        profile.setTags(new LinkedHashSet<>(tags));
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            // Concurrent requests can pass the email check before either commits.
            if (ex.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw new DuplicateSellerProfileEmailException();
            }
            throw ex;
        }
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getEmail(),
                profile.getDescription(), Set.copyOf(profile.getTags()));
    }
}
