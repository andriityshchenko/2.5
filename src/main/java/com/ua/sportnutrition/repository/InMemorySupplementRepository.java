package com.ua.sportnutrition.repository;

import com.ua.sportnutrition.domain.Brand;
import com.ua.sportnutrition.domain.Supplement;
import com.ua.sportnutrition.web.dto.DiscountedSupplementDto;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
@Profile("inmemory")
public class InMemorySupplementRepository implements SupplementRepository {

    private static final BigDecimal DISCOUNT_THRESHOLD = new BigDecimal("800.00");
    private static final BigDecimal DISCOUNT_RATE = new BigDecimal("0.85");

    private final Map<Long, Supplement> storage = new ConcurrentHashMap<>();
    private final Map<String, Brand> brands = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);
    private final AtomicLong brandSequence = new AtomicLong(0);

    @Override
    public List<Supplement> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public Optional<Supplement> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Supplement> findByCategory(String category) {
        return storage.values().stream()
                .filter(s -> category.equalsIgnoreCase(s.getCategory()))
                .toList();
    }

    @Override
    public Supplement save(Supplement supplement) {
        Brand brand = supplement.getBrand();
        if (brand != null && brand.getName() != null) {
            Brand resolved = brands.computeIfAbsent(
                    brand.getName().toLowerCase(Locale.ROOT),
                    k -> new Brand(brandSequence.incrementAndGet(), brand.getName(), brand.getCountry()));
            supplement.setBrand(resolved);
        }
        if (supplement.getId() == null) {
            supplement.setId(sequence.incrementAndGet());
        }
        storage.put(supplement.getId(), supplement);
        return supplement;
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }

    @Override
    public Page<Supplement> findAll(Pageable pageable) {
        return toPage(new ArrayList<>(storage.values()), pageable);
    }

    @Override
    public Page<Supplement> findFiltered(String category, String brand, Pageable pageable) {
        List<Supplement> filtered = storage.values().stream()
                .filter(s -> matchesFilter(s.getCategory(), category))
                .filter(s -> matchesFilter(s.getBrand() != null ? s.getBrand().getName() : null, brand))
                .toList();
        return toPage(filtered, pageable);
    }

    @Override
    public List<Supplement> searchFullText(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        List<String> tokens = Arrays.stream(query.toLowerCase(Locale.ROOT).split("\\s+"))
                .filter(t -> !t.isBlank())
                .toList();
        return storage.values().stream()
                .filter(s -> {
                    String haystack = String.join(" ",
                            safe(s.getName()),
                            safe(s.getBrand() != null ? s.getBrand().getName() : ""),
                            safe(s.getCategory()),
                            safe(s.getDescription()),
                            safe(s.getFlavor())).toLowerCase(Locale.ROOT);
                    List<String> words = Arrays.asList(haystack.split("[^\\p{L}\\p{Nd}]+"));
                    return tokens.stream().allMatch(words::contains);
                })
                .toList();
    }

    @Override
    public Page<DiscountedSupplementDto> findDiscounted(Pageable pageable) {
        List<DiscountedSupplementDto> discounted = storage.values().stream()
                .filter(s -> s.getPrice() != null && s.getPrice().compareTo(DISCOUNT_THRESHOLD) >= 0)
                .sorted(Comparator.comparing(Supplement::getId))
                .map(s -> new DiscountedSupplementDto(
                        s.getId(),
                        s.getName(),
                        s.getBrand() != null ? s.getBrand().getName() : null,
                        s.getPrice(),
                        s.getPrice().multiply(DISCOUNT_RATE).setScale(2, RoundingMode.HALF_UP),
                        s.getCategory()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), discounted.size());
        List<DiscountedSupplementDto> slice = start >= discounted.size() ? List.of() : discounted.subList(start, end);
        return new PageImpl<>(slice, pageable, discounted.size());
    }

    @Override
    public int countByCategoryViaFunction(String category) {
        return (int) storage.values().stream()
                .filter(s -> category != null && category.equalsIgnoreCase(s.getCategory()))
                .count();
    }

    private static boolean matchesFilter(String actual, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        return actual != null && actual.toLowerCase(Locale.ROOT)
                .contains(expected.trim().toLowerCase(Locale.ROOT));
    }

    private static Page<Supplement> toPage(List<Supplement> items, Pageable pageable) {
        List<Supplement> sorted = new ArrayList<>(items);
        if (pageable.getSort().isSorted()) {
            Comparator<Supplement> comparator = buildComparator(pageable.getSort());
            if (comparator != null) {
                sorted.sort(comparator);
            }
        }
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), sorted.size());
        List<Supplement> content = start >= sorted.size() ? List.of() : sorted.subList(start, end);
        return new PageImpl<>(content, pageable, sorted.size());
    }

    private static Comparator<Supplement> buildComparator(Sort sort) {
        Comparator<Supplement> combined = null;
        for (Sort.Order order : sort) {
            Comparator<Supplement> next = switch (order.getProperty()) {
                case "name" -> Comparator.comparing(Supplement::getName, Comparator.nullsLast(String::compareToIgnoreCase));
                case "price" -> Comparator.comparing(Supplement::getPrice, Comparator.nullsLast(BigDecimal::compareTo));
                case "weightGrams" -> Comparator.comparing(Supplement::getWeightGrams, Comparator.nullsLast(Integer::compareTo));
                case "category" -> Comparator.comparing(Supplement::getCategory, Comparator.nullsLast(String::compareToIgnoreCase));
                default -> Comparator.comparing(Supplement::getId, Comparator.nullsLast(Long::compareTo));
            };
            if (order.isDescending()) {
                next = next.reversed();
            }
            combined = combined == null ? next : combined.thenComparing(next);
        }
        return combined;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
