# Приклади запитів до SportNutrition API (ПЗ 2.3 + ПЗ 2.5)

## 1. Пагінація і сортування (дві різні сторінки)

```bash
# Сторінка 0 (перші 10 записів, відсортовані за зростанням ціни)
curl "http://localhost:8080/api/supplements/page?page=0&size=10&sort=price,asc"

# Сторінка 1 (наступні 10 записів)
curl "http://localhost:8080/api/supplements/page?page=1&size=10&sort=price,asc"

# Сортування за кількома полями (категорія ↑, ціна ↓)
curl "http://localhost:8080/api/supplements/page?page=0&size=10&sort=category,asc&sort=price,desc"
```

## 2. Повнотекстовий пошук (tsvector + GIN + ts_rank)

```bash
# Пошук за одним словом
curl "http://localhost:8080/api/supplements/search?q=%D0%BF%D1%80%D0%BE%D1%82%D0%B5%D1%97%D0%BD"

# Пошук за кількома словами (звужує результат через логічне І)
curl "http://localhost:8080/api/supplements/search?q=%D0%BA%D1%80%D0%B5%D0%B0%D1%82%D0%B8%D0%BD%20%D0%BC%D0%BE%D0%BD%D0%BE%D0%B3%D1%96%D0%B4%D1%80%D0%B0%D1%82"

# Пошук із ранжуванням за релевантністю (ts_rank)
curl "http://localhost:8080/api/supplements/search?q=%D0%B3%D0%BB%D1%8E%D1%82%D0%B0%D0%BC%D1%96%D0%BD"
```

## 3. Фільтр за полем (категорія / бренд) з пагінацією

```bash
# Фільтр за категорією
curl "http://localhost:8080/api/supplements/page?category=%D0%9F%D1%80%D0%BE%D1%82%D0%B5%D1%97%D0%BD&page=0&size=5&sort=price,desc"

# Фільтр за брендом
curl "http://localhost:8080/api/supplements/page?brand=Optimum&page=0&size=5"

# Комбінований фільтр (категорія + бренд)
curl "http://localhost:8080/api/supplements/page?category=%D0%9F%D1%80%D0%BE%D1%82%D0%B5%D1%97%D0%BD&brand=Optimum&page=0&size=5"
```

## 4. SQL VIEW (`supplements_discounted`) та збережена функція (`count_supplements_by_category`)

```bash
# Акційні добавки зі знижкою 15% (від 800 грн) — пагінація поверх VIEW
curl "http://localhost:8080/api/supplements/discounted?page=0&size=5"

# Підрахунок кількості добавок у категорії через збережену SQL-функцію
curl "http://localhost:8080/api/supplements/count?category=%D0%9F%D1%80%D0%BE%D1%82%D0%B5%D1%97%D0%BD"
```

## 5. Базовий CRUD (зворотна сумісність)

```bash
# Повний список карток або фільтр за точною категорією
curl http://localhost:8080/api/supplements
curl "http://localhost:8080/api/supplements?category=%D0%9A%D1%80%D0%B5%D0%B0%D1%82%D0%B8%D0%BD"

# Одна добавка з деталями
curl http://localhost:8080/api/supplements/1

# Створити нову добавку (201 Created)
curl -i -X POST http://localhost:8080/api/supplements \
  -H "Content-Type: application/json" \
  -d '{"name":"ISO100 Hydrolyzed","brand":"Dymatize","price":2450.00,"weightGrams":2270,"imageUrl":"/images/iso100.jpg","description":"Гідролізований сироватковий ізолят швидкого засвоєння.","category":"Протеїн","flavor":"Шоколад"}'

# Оновити добавку (200 OK)
curl -i -X PUT http://localhost:8080/api/supplements/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"100% Whey Gold Standard","brand":"Optimum Nutrition","price":1999.00,"weightGrams":2270,"imageUrl":"/images/whey-gold.jpg","description":"Оновлений опис.","category":"Протеїн","flavor":"Ваніль"}'

# Видалити добавку (204 No Content)
curl -i -X DELETE http://localhost:8080/api/supplements/25

# Неіснуюча добавка → 404 Not Found, невалідне тіло → 400 Bad Request
curl -i http://localhost:8080/api/supplements/999
curl -i -X POST http://localhost:8080/api/supplements \
  -H "Content-Type: application/json" \
  -d '{"name":"","brand":"","price":-10,"weightGrams":0,"category":""}'
```
