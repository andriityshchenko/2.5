package com.ua.sportnutrition.repository;

import com.ua.sportnutrition.domain.Supplement;
import com.ua.sportnutrition.web.dto.DiscountedSupplementDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface SupplementRepository {

    List<Supplement> findAll();

    Optional<Supplement> findById(Long id);

    List<Supplement> findByCategory(String category);

    Supplement save(Supplement supplement);

    boolean deleteById(Long id);

    Page<Supplement> findAll(Pageable pageable);

    Page<Supplement> findFiltered(String category, String brand, Pageable pageable);

    List<Supplement> searchFullText(String query);

    Page<DiscountedSupplementDto> findDiscounted(Pageable pageable);

    int countByCategoryViaFunction(String category);
}
