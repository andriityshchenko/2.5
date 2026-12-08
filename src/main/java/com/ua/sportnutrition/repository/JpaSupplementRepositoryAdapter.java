package com.ua.sportnutrition.repository;

import com.ua.sportnutrition.domain.Brand;
import com.ua.sportnutrition.domain.Supplement;
import com.ua.sportnutrition.web.dto.DiscountedSupplementDto;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Адаптер над {@link SupplementJpaRepository}, що реалізує доменний контракт {@link SupplementRepository} (DIP).
 */
@Repository
@Primary
public class JpaSupplementRepositoryAdapter implements SupplementRepository {

    private final SupplementJpaRepository jpaRepository;
    private final BrandJpaRepository brandJpaRepository;

    public JpaSupplementRepositoryAdapter(
            SupplementJpaRepository jpaRepository,
            BrandJpaRepository brandJpaRepository) {
        this.jpaRepository = jpaRepository;
        this.brandJpaRepository = brandJpaRepository;
    }

    @Override
    public List<Supplement> findAll() {
        return jpaRepository.findAll();
    }

    @Override
    public Optional<Supplement> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<Supplement> findByCategory(String category) {
        return jpaRepository.findByCategoryIgnoreCase(category);
    }

    @Override
    @Transactional
    public Supplement save(Supplement supplement) {
        Brand brand = supplement.getBrand();
        if (brand != null && brand.getId() == null) {
            String brandName = brand.getName();
            Brand resolved = brandJpaRepository.findByNameIgnoreCase(brandName)
                    .orElseGet(() -> brandJpaRepository.save(new Brand(null, brandName, brand.getCountry())));
            supplement.setBrand(resolved);
        }
        return jpaRepository.save(supplement);
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        if (!jpaRepository.existsById(id)) {
            return false;
        }
        jpaRepository.deleteById(id);
        return true;
    }

    @Override
    public Page<Supplement> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable);
    }

    @Override
    public Page<Supplement> findFiltered(String category, String brand, Pageable pageable) {
        String categoryPattern = toLikePattern(category);
        String brandPattern = toLikePattern(brand);
        return jpaRepository.findFiltered(categoryPattern, brandPattern, pageable);
    }

    @Override
    public List<Supplement> searchFullText(String query) {
        return jpaRepository.searchFullText(query);
    }

    @Override
    public Page<DiscountedSupplementDto> findDiscounted(Pageable pageable) {
        return jpaRepository.findDiscounted(pageable)
                .map(p -> new DiscountedSupplementDto(
                        p.getId(),
                        p.getName(),
                        p.getBrand(),
                        p.getOriginalPrice(),
                        p.getDiscountedPrice(),
                        p.getCategory()));
    }

    @Override
    public int countByCategoryViaFunction(String category) {
        return jpaRepository.countByCategoryViaFunction(category);
    }

    private static String toLikePattern(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
