# AgroMarket REST API

Барлық эндпоинттің тірі құжаттамасы — Swagger UI: **http://localhost:8080/swagger-ui.html** (OpenAPI JSON: `/v3/api-docs`).
Бұл файл — қысқа анықтамалық: эндпоинттер тізімі, рұқсаттар, қате форматы және негізгі мысалдар.

## 1. Жалпы ережелер

| Тақырып | Ереже |
|---|---|
| Базалық мекенжай | `http://localhost:8080` (сайт арқылы: `http://localhost:3000/api/...`) |
| Формат | JSON, UTF-8 |
| Аутентификация | `POST /api/auth/login` → JWT токен; әр сұраныста `Authorization: Bearer <токен>` (1 сағат жарамды) |
| Рөлдер | `BUYER` сатып алушы · `FARMER` фермер · `COURIER` курьер · `MODERATOR` модератор |
| Пагинация | `?page=1&size=20` (бет 1-ден басталады, ең көбі 100) → `{ items, total, page, size, totalPages }` |
| Файлдар | `multipart/form-data`, өріс аты `file`, 5 МБ-қа дейін |

## 2. Бірыңғай қате форматы

Барлық қате бір форматта қайтады (`GlobalExceptionHandler`, `SecurityConfig`):

```json
{
  "code": "VALIDATION",
  "message": "Деректер дұрыс толтырылмаған",
  "status": 400,
  "path": "/api/products",
  "timestamp": "2026-11-29T10:05:51.893Z",
  "fieldErrors": { "pricePerKg": "Баға 0-ден үлкен болуы керек" }
}
```

| Статус | Қашан | `code` мысалдары |
|---|---|---|
| 400 | Валидация, бизнес-ереже бұзылды | `VALIDATION`, `MIN_WEIGHT`, `REGION_NOT_SUPPORTED`, `PROMO_EXPIRED`, `CART_EMPTY` |
| 401 | Токен жоқ/жарамсыз, қате құпиясөз | `UNAUTHORIZED`, `INVALID_CREDENTIALS` |
| 403 | Рөл жеткіліксіз немесе бөтен ресурс | `FORBIDDEN` |
| 404 | Табылмады | `NOT_FOUND` |
| 409 | Күйге қайшы әрекет | `EMAIL_TAKEN`, `OUT_OF_STOCK`, `NO_DOCUMENT`, `ORDER_ALREADY_PROCESSED`, `INVALID_DELIVERY_STATUS` |
| 500 | Күтпеген қате (логқа жазылады) | `INTERNAL_ERROR` |

## 3. Эндпоинттер (46)

### Тіркелу және профиль — US-01

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| POST | `/api/auth/register` | барлығы | Тіркелу (BUYER, FARMER, COURIER); фермерге `regionId` міндетті → **201** |
| POST | `/api/auth/login` | барлығы | Кіру → JWT токен |
| GET | `/api/auth/me` | кірген | Ағымдағы пайдаланушы |
| PUT | `/api/auth/me` | кірген | Профильді өзгерту: аты, телефон, шаруашылық атауы |
| POST | `/api/farmer/documents` | FARMER | Верификация құжаты (PDF/JPG) → мәртебе `PENDING` |

### Модерация — US-02

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| GET | `/api/moderation/farmers/pending` | MODERATOR | Тексеруді күтіп тұрған фермерлер |
| GET | `/api/moderation/farmers/{id}/document` | MODERATOR | Фермер құжатын ашу |
| POST | `/api/moderation/farmers/{id}/approve` | MODERATOR | Растау (құжатсыз — **409**) |
| POST | `/api/moderation/farmers/{id}/reject` | MODERATOR | Бас тарту, `{ "reason": "..." }` |

### Каталог және өнімдер — US-03, US-04

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| GET | `/api/products` | барлығы | Каталог: `category`, `region`, `organic`, `minPrice`, `maxPrice`, `q`, `farmerId`, `page`, `size` |
| GET | `/api/products/{id}` | барлығы | Бір өнім |
| POST | `/api/products` | FARMER | Өнім қосу (тек расталған фермер) → **201** |
| PUT | `/api/products/{id}` | FARMER | Өз өнімін өзгерту (бөтен — **403**) |
| DELETE | `/api/products/{id}` | FARMER | Өз өнімін жою → **204** |
| POST | `/api/products/{id}/photo` | FARMER | Фото (JPG/PNG) |
| GET | `/api/farmer/products` | FARMER | Менің өнімдерім |
| GET | `/api/catalog/regions` | барлығы | Өңірлер |
| GET | `/api/catalog/categories` | барлығы | Санаттар |
| GET | `/api/files/products/{name}` | барлығы | Өнім фотосы (MinIO-дан) |

### Себет — US-05, US-06, US-07

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| GET | `/api/cart` | BUYER | Себет: әр жолдың жеңілдіктері және жалпы сома |
| POST | `/api/cart/items` | BUYER | `{ productId, quantityKg }` — қосу (бар болса, салмақ қосылады) |
| PUT | `/api/cart/items/{productId}` | BUYER | `{ quantityKg }` — салмақты өзгерту |
| DELETE | `/api/cart/items/{productId}` | BUYER | Жолды алып тастау |
| DELETE | `/api/cart` | BUYER | Себетті тазалау → **204** |

### Тапсырыс және төлем — US-08, US-09, US-10

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| POST | `/api/orders/preview` | BUYER | Алдын ала есеп (сақталмайды): тексерулер, жеңілдіктер, жеткізу |
| POST | `/api/orders` | BUYER | Рәсімдеу → **201**, себет тазаланады |
| POST | `/api/orders/{id}/pay` | BUYER | Төлеу: `CARD` → `PAID`, `CASH` → `AWAITING_CASH` |
| GET | `/api/orders` | BUYER | Менің тапсырыстарым |
| GET | `/api/orders/{id}` | BUYER | Бір тапсырыс (бөтен — **404**) |

### Фермер кабинеті — US-11, US-12

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| GET | `/api/farmer/orders` | FARMER | Маған келген ішкі тапсырыстар |
| POST | `/api/farmer/orders/{subOrderId}/hand-over` | FARMER | Өзі алып кету: бердім (`NEW → DELIVERED`) |
| GET | `/api/farmer/stats` | FARMER | Дашборд: түсім, сатылған кг, топ өнімдер, 7 күн |

### Курьер — US-10, US-14

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| GET | `/api/courier/deliveries/available` | COURIER | Алуға болатын тапсырыстар |
| GET | `/api/courier/deliveries` | COURIER | Маған тағайындалғандар |
| POST | `/api/courier/deliveries/{id}/take` | COURIER | `NEW → ASSIGNED` |
| POST | `/api/courier/deliveries/{id}/pick-up` | COURIER | `ASSIGNED → PICKED_UP` |
| POST | `/api/courier/deliveries/{id}/deliver` | COURIER | `PICKED_UP → DELIVERED` |
| GET | `/api/courier/orders` | COURIER | Қолма-қол төлемді күтіп тұрған тапсырыстар |
| POST | `/api/courier/orders/{id}/confirm-cash` | COURIER | Ақша алынды: `AWAITING_CASH → PAID` |

### Пікірлер, хабарламалар, ауа райы — US-11, US-13

| Әдіс | Жол | Кім | Сипаттама |
|---|---|---|---|
| POST | `/api/reviews` | BUYER | `{ subOrderId, rating 1–5, comment }` — тек жеткізілгеннен кейін, бір рет → **201** |
| GET | `/api/farmers/{id}` | барлығы | Фермердің ашық профилі: рейтинг, пікір саны |
| GET | `/api/farmers/{id}/reviews` | барлығы | Фермер туралы пікірлер |
| GET | `/api/notifications` | кірген | Менің хабарламаларым |
| POST | `/api/notifications/{id}/read` | кірген | Оқылды деп белгілеу |
| GET | `/api/weather?region=Алматы` | барлығы | **Сыртқы API** (Open-Meteo): 3 күндік болжам, кеңес; сервис құласа — `available: false` |
| GET | `/api/health` | барлығы | Backend жұмыс істеп тұр ма |

## 4. Мысалдар

**Кіру**

```http
POST /api/auth/login
Content-Type: application/json

{ "email": "cafe@mail.kz", "password": "secret123" }
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "user": { "id": 2, "email": "cafe@mail.kz", "name": "«Дастархан» кафесі", "role": "BUYER" }
}
```

**Каталог сүзгісі**

```http
GET /api/products?category=Көкөніс&region=Алматы облысы&organic=true&page=1&size=20
```

**Тапсырыстың алдын ала есебі** (60 кг қызанақ, промокод AGRO10)

```http
POST /api/orders/preview
Authorization: Bearer <токен>

{ "deliveryRegion": "Алматы", "deliveryMethod": "CITY_COURIER", "distanceKm": 0, "paymentMethod": "CARD", "promoCode": "AGRO10" }
```

```json
{
  "lines": [{
    "productName": "Қызанақ", "quantityKg": 60, "basePrice": 36000.00, "total": 27702.00,
    "discounts": [
      { "label": "Көтерме жеңілдік 10% (50 кг-нан бастап)", "amount": 3600.00 },
      { "label": "Маусымдық жеңілдік 5%", "amount": 1620.00 },
      { "label": "Промокод AGRO10 (10%)", "amount": 3078.00 }
    ]
  }],
  "itemsTotal": 27702.00, "deliveryTitle": "Қала ішіндегі курьер", "deliveryCost": 1500.00, "total": 29202.00
}
```

## 5. Демо аккаунттар

Құпиясөз барлығына: `secret123`

| Email | Рөл |
|---|---|
| `cafe@mail.kz` | BUYER |
| `aidar@farm.kz`, `gulnar@farm.kz` | FARMER (расталған) |
| `asqar@farm.kz` | FARMER (тексерілуде) |
| `courier@agromarket.kz` | COURIER |
| `admin@agromarket.kz` | MODERATOR |
