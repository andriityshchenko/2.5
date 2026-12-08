package com.ua.sportnutrition.web;

import com.ua.sportnutrition.service.SupplementService;
import com.ua.sportnutrition.web.dto.CategoryCountDto;
import com.ua.sportnutrition.web.dto.DiscountedSupplementDto;
import com.ua.sportnutrition.web.dto.PageDto;
import com.ua.sportnutrition.web.dto.SupplementCardDto;
import com.ua.sportnutrition.web.dto.SupplementDetailDto;
import com.ua.sportnutrition.web.dto.SupplementRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/supplements")
public class SupplementController {

    private final SupplementService supplementService;

    public SupplementController(SupplementService supplementService) {
        this.supplementService = supplementService;
    }

    @GetMapping
    public List<SupplementCardDto> list(@RequestParam(required = false) String category) {
        return supplementService.findAll(category);
    }

    @GetMapping("/page")
    public PageDto<SupplementCardDto> page(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return supplementService.findPage(category, brand, pageable);
    }

    @GetMapping("/search")
    public List<SupplementCardDto> search(@RequestParam("q") String query) {
        return supplementService.search(query);
    }

    @GetMapping("/discounted")
    public PageDto<DiscountedSupplementDto> discounted(
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return supplementService.findDiscounted(pageable);
    }

    @GetMapping("/count")
    public CategoryCountDto countByCategory(@RequestParam String category) {
        return supplementService.countByCategory(category);
    }

    @GetMapping("/{id}")
    public SupplementDetailDto getOne(@PathVariable Long id) {
        return supplementService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupplementDetailDto create(@Valid @RequestBody SupplementRequest request) {
        return supplementService.create(request);
    }

    @PutMapping("/{id}")
    public SupplementDetailDto update(@PathVariable Long id,
                                      @Valid @RequestBody SupplementRequest request) {
        return supplementService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        supplementService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
