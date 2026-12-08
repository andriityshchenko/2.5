package com.ua.sportnutrition.service;

import com.ua.sportnutrition.web.dto.CategoryCountDto;
import com.ua.sportnutrition.web.dto.DiscountedSupplementDto;
import com.ua.sportnutrition.web.dto.PageDto;
import com.ua.sportnutrition.web.dto.SupplementCardDto;
import com.ua.sportnutrition.web.dto.SupplementDetailDto;
import com.ua.sportnutrition.web.dto.SupplementRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SupplementService {

    List<SupplementCardDto> findAll(String category);

    PageDto<SupplementCardDto> findPage(String category, String brand, Pageable pageable);

    List<SupplementCardDto> search(String query);

    PageDto<DiscountedSupplementDto> findDiscounted(Pageable pageable);

    CategoryCountDto countByCategory(String category);

    SupplementDetailDto findById(Long id);

    SupplementDetailDto create(SupplementRequest request);

    SupplementDetailDto update(Long id, SupplementRequest request);

    void delete(Long id);
}
