package com.ua.sportnutrition.service;

import com.ua.sportnutrition.domain.Supplement;
import com.ua.sportnutrition.exception.SupplementNotFoundException;
import com.ua.sportnutrition.repository.SupplementRepository;
import com.ua.sportnutrition.service.mapper.SupplementMapper;
import com.ua.sportnutrition.web.dto.CategoryCountDto;
import com.ua.sportnutrition.web.dto.DiscountedSupplementDto;
import com.ua.sportnutrition.web.dto.PageDto;
import com.ua.sportnutrition.web.dto.SupplementCardDto;
import com.ua.sportnutrition.web.dto.SupplementDetailDto;
import com.ua.sportnutrition.web.dto.SupplementRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SupplementServiceImpl implements SupplementService {

    private final SupplementRepository repository;
    private final SupplementMapper mapper;

    public SupplementServiceImpl(SupplementRepository repository, SupplementMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<SupplementCardDto> findAll(String category) {
        List<Supplement> supplements = (category == null || category.isBlank())
                ? repository.findAll()
                : repository.findByCategory(category);
        return supplements.stream().map(mapper::toCard).toList();
    }

    @Override
    public PageDto<SupplementCardDto> findPage(String category, String brand, Pageable pageable) {
        boolean hasCategory = category != null && !category.isBlank();
        boolean hasBrand = brand != null && !brand.isBlank();
        Page<Supplement> page = (hasCategory || hasBrand)
                ? repository.findFiltered(category, brand, pageable)
                : repository.findAll(pageable);
        return PageDto.from(page.map(mapper::toCard));
    }

    @Override
    public List<SupplementCardDto> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return repository.searchFullText(query.trim()).stream()
                .map(mapper::toCard)
                .toList();
    }

    @Override
    public PageDto<DiscountedSupplementDto> findDiscounted(Pageable pageable) {
        return PageDto.from(repository.findDiscounted(pageable));
    }

    @Override
    public CategoryCountDto countByCategory(String category) {
        return new CategoryCountDto(category, repository.countByCategoryViaFunction(category));
    }

    @Override
    public SupplementDetailDto findById(Long id) {
        Supplement supplement = repository.findById(id)
                .orElseThrow(() -> new SupplementNotFoundException(id));
        return mapper.toDetail(supplement);
    }

    @Override
    @Transactional
    public SupplementDetailDto create(SupplementRequest request) {
        Supplement supplement = mapper.toDomain(request);
        supplement.setId(null);
        return mapper.toDetail(repository.save(supplement));
    }

    @Override
    @Transactional
    public SupplementDetailDto update(Long id, SupplementRequest request) {
        repository.findById(id)
                .orElseThrow(() -> new SupplementNotFoundException(id));
        Supplement supplement = mapper.toDomain(request);
        supplement.setId(id);
        return mapper.toDetail(repository.save(supplement));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new SupplementNotFoundException(id);
        }
    }
}
