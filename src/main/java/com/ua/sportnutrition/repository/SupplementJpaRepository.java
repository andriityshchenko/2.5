package com.ua.sportnutrition.repository;

import com.ua.sportnutrition.domain.Supplement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplementJpaRepository extends JpaRepository<Supplement, Long> {

    @Override
    @EntityGraph(attributePaths = { "brand" })
    List<Supplement> findAll();

    @Override
    @EntityGraph(attributePaths = { "brand" })
    Optional<Supplement> findById(Long id);

    @EntityGraph(attributePaths = { "brand" })
    List<Supplement> findByCategoryIgnoreCase(String category);

    @Override
    @EntityGraph(attributePaths = { "brand" })
    Page<Supplement> findAll(Pageable pageable);

    /**
     * Запит без @EntityGraph — використовується для демонстрації проблеми N+1 у тестах/логах.
     */
    @Query("SELECT s FROM Supplement s")
    Page<Supplement> findAllWithoutEntityGraph(Pageable pageable);

    @EntityGraph(attributePaths = { "brand" })
    Page<Supplement> findByCategoryContainingIgnoreCase(String category, Pageable pageable);

    @EntityGraph(attributePaths = { "brand" })
    @Query("""
            SELECT s FROM Supplement s
            WHERE (:categoryPattern IS NULL OR LOWER(s.category) LIKE CAST(:categoryPattern AS string))
              AND (:brandPattern IS NULL OR LOWER(s.brand.name) LIKE CAST(:brandPattern AS string))
            """)
    Page<Supplement> findFiltered(
            @Param("categoryPattern") String categoryPattern,
            @Param("brandPattern") String brandPattern,
            Pageable pageable);

    @Query(value = """
            SELECT s.*
            FROM supplements s
            WHERE s.search_vector @@ plainto_tsquery('simple', :q)
            ORDER BY ts_rank(s.search_vector, plainto_tsquery('simple', :q)) DESC, s.id
            """, nativeQuery = true)
    List<Supplement> searchFullText(@Param("q") String query);

    @Query(
            value = """
                    SELECT id,
                           name,
                           brand,
                           original_price AS originalPrice,
                           discounted_price AS discountedPrice,
                           category
                    FROM supplements_discounted
                    """,
            countQuery = "SELECT COUNT(*) FROM supplements_discounted",
            nativeQuery = true
    )
    Page<DiscountedSupplementProjection> findDiscounted(Pageable pageable);

    @Query(value = "SELECT count_supplements_by_category(:category)", nativeQuery = true)
    int countByCategoryViaFunction(@Param("category") String category);
}
