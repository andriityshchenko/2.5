package com.ua.sportnutrition.repository;

import com.ua.sportnutrition.domain.Brand;
import com.ua.sportnutrition.domain.Supplement;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class SupplementRepositoryDataJpaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private SupplementJpaRepository supplementRepository;

    @Autowired
    private BrandJpaRepository brandRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Autowired
    private EntityManager entityManager;

    private Brand optimumNutrition;

    @BeforeEach
    void cleanDatabase() {
        // Очищення стартового сіду Liquibase в межах транзакції тесту для повної автономності
        supplementRepository.deleteAllInBatch();
        brandRepository.deleteAllInBatch();
        testEntityManager.flush();
        testEntityManager.clear();

        optimumNutrition = testEntityManager.persistAndFlush(
                new Brand(null, "Optimum Nutrition", "USA"));
    }

    @Test
    void page_returnsRequestedSizeAndTotalElementsWithSorting() {
        for (int i = 1; i <= 25; i++) {
            testEntityManager.persist(new Supplement(
                    null,
                    "Supplement " + i,
                    optimumNutrition,
                    BigDecimal.valueOf(300L + i * 25L),
                    500 + i * 10,
                    "/images/s" + i + ".jpg",
                    "Опис добавки " + i,
                    i % 2 == 0 ? "Протеїн" : "Креатин",
                    "Шоколад"
            ));
        }
        testEntityManager.flush();
        testEntityManager.clear();

        Page<Supplement> firstPage = supplementRepository.findAll(
                PageRequest.of(0, 10, Sort.by(Sort.Order.asc("price"))));
        Page<Supplement> lastPage = supplementRepository.findAll(
                PageRequest.of(2, 10, Sort.by(Sort.Order.asc("price"))));

        assertThat(firstPage.getContent()).hasSize(10);
        assertThat(firstPage.getNumber()).isZero();
        assertThat(firstPage.getSize()).isEqualTo(10);
        assertThat(firstPage.getTotalElements()).isEqualTo(25);
        assertThat(firstPage.getTotalPages()).isEqualTo(3);
        assertThat(firstPage.getContent().get(0).getPrice())
                .isLessThanOrEqualTo(firstPage.getContent().get(9).getPrice());

        assertThat(lastPage.getContent()).hasSize(5);
    }

    @Test
    void search_findsByWord_notSubstring() {
        Supplement exactWord = testEntityManager.persist(new Supplement(
                null,
                "Креатин моногідрат чистий",
                optimumNutrition,
                new BigDecimal("650.00"),
                500,
                "/images/creatine.jpg",
                "Для зростання силових показників",
                "Креатин",
                "Без смаку"
        ));
        testEntityManager.persist(new Supplement(
                null,
                "Суперкреатиновий комплекс",
                optimumNutrition,
                new BigDecimal("990.00"),
                400,
                "/images/super.jpg",
                "Енергетична матриця перед тренуванням",
                "Передтренувальник",
                "Лимон"
        ));
        testEntityManager.flush();
        testEntityManager.clear();

        List<Supplement> found = supplementRepository.searchFullText("креатин");

        assertThat(found).extracting(Supplement::getId)
                .containsExactly(exactWord.getId());
    }

    @Test
    void search_multiWordQuery_narrowsResults() {
        Supplement bothWords = testEntityManager.persist(new Supplement(
                null,
                "Креатин моногідрат 100%",
                optimumNutrition,
                new BigDecimal("700.00"),
                500,
                "/images/creatine-mono.jpg",
                "Мікронізований порошок без смаку",
                "Креатин",
                "Без смаку"
        ));
        testEntityManager.persist(new Supplement(
                null,
                "Креатин гідрохлорид HCL",
                optimumNutrition,
                new BigDecimal("820.00"),
                300,
                "/images/creatine-hcl.jpg",
                "Концентрована формула у капсулах",
                "Креатин",
                "Без смаку"
        ));
        testEntityManager.flush();
        testEntityManager.clear();

        List<Supplement> found = supplementRepository.searchFullText("креатин моногідрат");

        assertThat(found).extracting(Supplement::getId)
                .containsExactly(bothWords.getId());
    }

    @Test
    void search_ranksMoreRelevantMatchHigher() {
        Supplement lowRelevance = testEntityManager.persist(new Supplement(
                null,
                "Відновлювальний комплекс",
                optimumNutrition,
                new BigDecimal("880.00"),
                400,
                "/images/recovery.jpg",
                "Містить амінокислоти та глютамін у базовому дозуванні",
                "Амінокислоти",
                "Апельсин"
        ));
        Supplement highRelevance = testEntityManager.persist(new Supplement(
                null,
                "Глютамін мікронізований",
                optimumNutrition,
                new BigDecimal("540.00"),
                450,
                "/images/glutamine.jpg",
                "Чистий глютамін для відновлення м'язів та імунітету",
                "Амінокислоти",
                "Без смаку"
        ));
        testEntityManager.flush();
        testEntityManager.clear();

        List<Supplement> found = supplementRepository.searchFullText("глютамін");

        assertThat(found).extracting(Supplement::getId)
                .containsExactly(highRelevance.getId(), lowRelevance.getId());
    }

    @Test
    void findFiltered_filtersByOptionalCategoryAndBrandPatterns() {
        Brand myProtein = testEntityManager.persistAndFlush(new Brand(null, "MyProtein", "UK"));

        Supplement match = testEntityManager.persist(new Supplement(
                null,
                "Impact Whey Isolate",
                myProtein,
                new BigDecimal("2150.00"),
                2500,
                "/images/isolate.jpg",
                "Очищений ізолят",
                "Протеїн",
                "Ваніль"
        ));
        testEntityManager.persist(new Supplement(
                null,
                "100% Whey Gold Standard",
                optimumNutrition,
                new BigDecimal("1850.00"),
                2270,
                "/images/gold.jpg",
                "Сироватковий протеїн",
                "Протеїн",
                "Шоколад"
        ));
        testEntityManager.persist(new Supplement(
                null,
                "Creatine Pure",
                myProtein,
                new BigDecimal("590.00"),
                500,
                "/images/creatine.jpg",
                "Креатин",
                "Креатин",
                "Без смаку"
        ));
        testEntityManager.flush();
        testEntityManager.clear();

        Page<Supplement> filtered = supplementRepository.findFiltered(
                "%прот%",
                "%myprotein%",
                PageRequest.of(0, 10, Sort.by("price").descending()));

        assertThat(filtered.getTotalElements()).isEqualTo(1);
        assertThat(filtered.getContent().get(0).getId()).isEqualTo(match.getId());
        assertThat(filtered.getContent().get(0).getBrand().getName()).isEqualTo("MyProtein");
    }

    @Test
    void findAll_withEntityGraph_loadsBrandWithoutNPlus1Queries() {
        Brand b1 = optimumNutrition;
        Brand b2 = testEntityManager.persist(new Brand(null, "BSN", "USA"));
        Brand b3 = testEntityManager.persist(new Brand(null, "Cellucor", "USA"));

        testEntityManager.persist(new Supplement(
                null, "Whey Gold", b1, new BigDecimal("1850.00"), 2270,
                "/1.jpg", "Опис 1", "Протеїн", "Шоколад"));
        testEntityManager.persist(new Supplement(
                null, "Syntha-6", b2, new BigDecimal("1680.00"), 2270,
                "/2.jpg", "Опис 2", "Протеїн", "Полуниця"));
        testEntityManager.persist(new Supplement(
                null, "C4 Original", b3, new BigDecimal("1120.00"), 390,
                "/3.jpg", "Опис 3", "Передтренувальник", "Лимон"));
        testEntityManager.flush();
        testEntityManager.clear();

        SessionFactory sessionFactory = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class);
        Statistics statistics = sessionFactory.getStatistics();
        statistics.setStatisticsEnabled(true);

        // 1. Без @EntityGraph виникає N+1: 1 SELECT списку + N окремих SELECT по brands
        statistics.clear();
        Page<Supplement> lazyPage = supplementRepository.findAllWithoutEntityGraph(PageRequest.of(0, 10));
        List<String> lazyBrandNames = lazyPage.getContent().stream()
                .map(s -> s.getBrand().getName())
                .toList();
        long queriesWithoutGraph = statistics.getPrepareStatementCount();

        assertThat(lazyBrandNames).containsExactlyInAnyOrder("Optimum Nutrition", "BSN", "Cellucor");
        assertThat(queriesWithoutGraph).isGreaterThanOrEqualTo(4);

        testEntityManager.clear();

        // 2. З @EntityGraph(attributePaths = { "brand" }) усе вантажиться одним LEFT JOIN без N+1
        statistics.clear();
        Page<Supplement> graphPage = supplementRepository.findAll(PageRequest.of(0, 10));
        List<String> graphBrandNames = graphPage.getContent().stream()
                .map(s -> s.getBrand().getName())
                .toList();
        long queriesWithGraph = statistics.getPrepareStatementCount();

        assertThat(graphBrandNames).containsExactlyInAnyOrder("Optimum Nutrition", "BSN", "Cellucor");
        assertThat(queriesWithGraph).isLessThanOrEqualTo(2);
    }

    @Test
    void discountedViewAndStoredFunction_workOnRealPostgres() {
        testEntityManager.persist(new Supplement(
                null, "Expensive Whey", optimumNutrition, new BigDecimal("1000.00"), 2000,
                "/w.jpg", "Протеїн", "Протеїн", "Ваніль"));
        testEntityManager.persist(new Supplement(
                null, "Budget Creatine", optimumNutrition, new BigDecimal("500.00"), 500,
                "/c.jpg", "Креатин", "Креатин", "Без смаку"));
        testEntityManager.flush();
        testEntityManager.clear();

        Page<DiscountedSupplementProjection> discounted = supplementRepository.findDiscounted(PageRequest.of(0, 10));
        int proteinCount = supplementRepository.countByCategoryViaFunction("протеїн");

        assertThat(discounted.getTotalElements()).isEqualTo(1);
        DiscountedSupplementProjection item = discounted.getContent().get(0);
        assertThat(item.getName()).isEqualTo("Expensive Whey");
        assertThat(item.getBrand()).isEqualTo("Optimum Nutrition");
        assertThat(item.getDiscountedPrice()).isEqualByComparingTo("850.00");
        assertThat(proteinCount).isEqualTo(1);
    }
}
