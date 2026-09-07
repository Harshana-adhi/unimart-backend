package lk.ac.kln.unimart.listing.service;

import lk.ac.kln.unimart.auth.entity.Role;
import lk.ac.kln.unimart.auth.entity.User;
import lk.ac.kln.unimart.auth.repository.UserRepository;
import lk.ac.kln.unimart.common.exception.ConflictException;
import lk.ac.kln.unimart.common.exception.ForbiddenException;
import lk.ac.kln.unimart.common.exception.ResourceNotFoundException;
import lk.ac.kln.unimart.listing.dto.ListingRequest;
import lk.ac.kln.unimart.listing.dto.ListingResponse;
import lk.ac.kln.unimart.listing.entity.Category;
import lk.ac.kln.unimart.listing.entity.Listing;
import lk.ac.kln.unimart.listing.entity.ListingStatus;
import lk.ac.kln.unimart.listing.mapper.ListingMapper;
import lk.ac.kln.unimart.listing.repository.CategoryRepository;
import lk.ac.kln.unimart.listing.repository.ListingRepository;
import lk.ac.kln.unimart.listing.repository.ListingSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ListingService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ListingRepository listings;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final ListingMapper mapper;

    public ListingService(ListingRepository listings, CategoryRepository categories,
                           UserRepository users, ListingMapper mapper) {
        this.listings = listings;
        this.categories = categories;
        this.users = users;
        this.mapper = mapper;
    }

    @Transactional
    public ListingResponse create(ListingRequest request, String email) {
        User seller = users.findByUniversityEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Category category = categories.findByIdAndActiveTrue(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Listing listing = new Listing();
        listing.setSeller(seller);
        listing.setCategory(category);
        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setPrice(request.price());
        listing.setStatus(ListingStatus.AVAILABLE);
        listing.setCreatedAt(Instant.now());
        listing.setUpdatedAt(Instant.now());
        return mapper.toResponse(listings.save(listing));
    }

    @Transactional(readOnly = true)
    public ListingResponse get(Long id) {
        Listing listing = listings.findByIdAndStatusNot(id, ListingStatus.ARCHIVED)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
        return mapper.toResponse(listing);
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> search(String q, Long categoryId, ListingStatus status, Long sellerId, Pageable pageable) {
        int cappedSize = Math.min(pageable.getPageSize() <= 0 ? 20 : pageable.getPageSize(), MAX_PAGE_SIZE);
        Pageable capped = PageRequest.of(pageable.getPageNumber(), cappedSize, pageable.getSort());

        // Public browsing hides archived listings. Requesting a specific seller's
        // own listings (My Listings page) shows everything, archived included.
        // An explicit always-true lambda is used here instead of
        // Specification.where(null) — your Spring Data JPA version added a second
        // where(...) overload (for PredicateSpecification), which makes a bare
        // null argument ambiguous between the two overloads at compile time.
        Specification<Listing> spec = sellerId != null
                ? (root, query, cb) -> cb.conjunction()
                : ListingSpecifications.notArchived();
        if (q != null && !q.isBlank()) {
            spec = spec.and(ListingSpecifications.titleContains(q));
        }
        if (categoryId != null) {
            spec = spec.and(ListingSpecifications.hasCategory(categoryId));
        }
        if (status != null) {
            spec = spec.and(ListingSpecifications.hasStatus(status));
        }
        if (sellerId != null) {
            spec = spec.and(ListingSpecifications.hasSeller(sellerId));
        }
        return listings.findAll(spec, capped).map(mapper::toResponse);
    }

    @Transactional
    public ListingResponse update(Long id, ListingRequest request, String email) {
        Listing listing = requireOwnedListing(id, email);
        Category category = categories.findByIdAndActiveTrue(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setPrice(request.price());
        listing.setCategory(category);
        listing.setUpdatedAt(Instant.now());
        return mapper.toResponse(listing);
    }

    @Transactional
    public void archive(Long id, String email) {
        Listing listing = requireOwnedListing(id, email);
        if (listing.getStatus() == ListingStatus.SOLD) {
            throw new ConflictException("Sold listings cannot be deleted");
        }
        listing.setStatus(ListingStatus.ARCHIVED);
        listing.setUpdatedAt(Instant.now());
    }

    private Listing requireOwnedListing(Long id, String email) {
        Listing listing = listings.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
        boolean isOwner = listing.getSeller().getUniversityEmail().equalsIgnoreCase(email);
        boolean isAdmin = users.findByUniversityEmail(email)
                .map(u -> u.getRole() == Role.ADMIN)
                .orElse(false);
        if (!isOwner && !isAdmin) {
            throw new ForbiddenException("You do not own this listing");
        }
        return listing;
    }
}
