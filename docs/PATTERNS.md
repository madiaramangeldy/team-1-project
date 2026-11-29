# Design Patterns — AgroMarket

Жобада **8 классикалық (GoF) паттерн үш топтан** және **1 enterprise паттерн** қолданылады. Әр паттерн нақты мәселені шешеді, нақты user story-ге байланған; GoF паттерндердің бәрі unit-тестпен тексерілген. Әр бөлімде **«Неге осы паттерн?»** кестесі бар: қандай басқа нұсқаларды қарастырдық және неге таңдамадық.

| # | Паттерн | Тобы | Қай жерде | User story | Тест |
|---|---|---|---|---|---|
| 1 | [Factory Method](#1-factory-method) | Creational | `delivery`, `payments` | US-08, US-10 | `OrdersTest`, `CheckoutServiceTest` |
| 2 | [Builder](#2-builder) | Creational | `catalog` (`ProductEntity.Builder`) | US-03 | `ProductBuilderTest` |
| 3 | [Decorator](#3-decorator) | Structural | `pricing` | US-05, US-06, US-07 | `CartAndPricingTest`, `ShoppingCartServiceTest` |
| 4 | [Adapter](#4-adapter) | Structural | `payments`, `common/storage`, `weather` | US-01, US-03, US-10 | `OrdersTest`, `ProductPhotoTest`, `WeatherServiceTest` |
| 5 | [Strategy](#5-strategy) | Behavioral | `delivery` | US-08 | `OrdersTest`, `CheckoutServiceTest` |
| 6 | [Chain of Responsibility](#6-chain-of-responsibility) | Behavioral | `orders`, `security` | US-01, US-09 | `OrdersTest`, `CheckoutServiceTest` |
| 7 | [Observer](#7-observer) | Behavioral | `common`, `notifications`, `analytics`, `catalog` | US-02, US-11, US-12, US-13, US-14 | `SalesStatsTest`, `ReviewTest`, `DeliveryTest` |
| 8 | [State](#8-state) | Behavioral | `orders` (жеткізу мәртебесі) | US-14 | `DeliveryTest` |
| 9 | [Specification](#9-specification) | Enterprise (DDD) | `catalog` | US-04 | Swagger |

### Әр user story-дегі паттерн

| User story | Паттерн | Кодтағы орны |
|---|---|---|
| US-01 Фермердің тіркелуі | Adapter, Chain of Responsibility | `FileStorage` ← `MinioFileStorage` (құжат), `JwtAuthenticationFilter` (Spring Security тізбегі) |
| US-02 Верификация | Observer | `FarmerVerifiedEvent` → `FarmerVerificationListener` |
| US-03 Өнім қосу | Builder, Adapter | `ProductEntity.Builder`, `MinioFileStorage` (фото) |
| US-04 Каталогты сүзу | Specification | `ProductSpecifications.catalog(Filter)` |
| US-05 Себет | Decorator | `ShoppingCartService` → `PricingService.calculate` |
| US-06 Көтерме баға | Decorator | `WholesaleDiscount` |
| US-07 Маусымдық жеңілдік, промокод | Decorator | `SeasonalDiscount`, `PromoCodeDiscount` |
| US-08 Жеткізу тәсілі | Strategy, Factory Method | `DeliveryCostStrategy`, `DeliveryStrategyFactory` |
| US-09 Тапсырыс рәсімдеу | Chain of Responsibility | `OrderChecks`: қалдық → салмақ → өңір → алаяқтық |
| US-10 Төлем | Adapter, Factory Method | `StripeAdapter`, `CashOnDeliveryAdapter`, `PaymentGatewayFactory` |
| US-11 Төлем туралы хабарлама | Observer | `OrderPaidEvent` → `StockListener`, `OrderNotificationListener` |
| US-12 Сату дашборды | Observer | `OrderPaidEvent` → `SalesStatsListener` → `farmer_sales` кестесі |
| US-13 Пікір | Observer | `ReviewCreatedEvent` → `ReviewNotificationListener` |
| US-14 Жеткізу мәртебесі | State, Observer | `DeliveryStatus`, `DeliveryStatusChangedEvent` |

Код: `backend/src/main/java/kz/agromarket/` · Тесттер: `backend/src/test/java/kz/agromarket/`

---

## 1. Factory Method

**Тобы:** Creational (жасаушы)

**Мәселе:** `OrdersService` жеткізу стратегиясын немесе төлем адаптерін өзі `new StripeAdapter()` арқылы жасаса, ол нақты кластарға тәуелді болады. Провайдерді ауыстыру үшін `OrdersService`-ті өзгерту керек болар еді.

**Шешім:** объект жасауды бөлек фабрикаға береміз. Сервис тек «маған карта төлемі керек» дейді, фабрика керекті класты таңдап жасайды.

**Файлдар:**
- [`delivery/DeliveryStrategyFactory.java`](../backend/src/main/java/kz/agromarket/delivery/DeliveryStrategyFactory.java)
- [`payments/PaymentGatewayFactory.java`](../backend/src/main/java/kz/agromarket/payments/PaymentGatewayFactory.java)

```mermaid
classDiagram
    class PaymentGatewayFactory {
        -CardProvider cardProvider
        +create(PaymentMethod) PaymentGateway
    }
    class PaymentGateway {
        <<interface>>
        +pay(PaymentRequest) PaymentResult
    }
    class StripeAdapter
    class CashOnDeliveryAdapter
    class OrdersService
    OrdersService --> PaymentGatewayFactory : пайдаланады
    PaymentGatewayFactory ..> StripeAdapter : жасайды
    PaymentGatewayFactory ..> CashOnDeliveryAdapter : жасайды
    PaymentGateway <|.. StripeAdapter
    PaymentGateway <|.. CashOnDeliveryAdapter
```

```java
PaymentGateway gateway = paymentFactory.create(order.getPaymentMethod());
PaymentResult result = gateway.pay(request); // қай провайдер екенін OrdersService білмейді
```

**Нәтиже:** карта провайдері `application.yml`-да ауыстырылады (`card-provider: STRIPE`), `OrdersService` өзгермейді.

### Неге Factory Method? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| Сервисте `new StripeAdapter()` | Сервис нақты класқа байланады — провайдерді ауыстыру үшін сервис кодын өзгерту керек |
| Сервис ішінде `switch (method)` | Әр жаңа тәсіл `CheckoutService`-ті өзгертеді (O принципі бұзылады), тест қиындайды |
| Abstract Factory | Ол өзара байланысты объектілер **отбасын** жасайды; бізде бір ғана өнім (стратегия немесе адаптер) — артық күрделілік |
| Тек Spring DI | DI объектіні қосымша **іске қосылғанда** бір рет таңдайды, ал бізге таңдау **әр сұраныста** керек (сатып алушы тәсілді өзі таңдайды) |

**Тест:** `OrdersTest`, `CheckoutServiceTest`

---

## 2. Builder

**Тобы:** Creational (жасаушы) · **User story:** US-03

**Мәселе:** өнімде 11 өріс бар, жартысы міндетті емес (жеңілдіктер, маусым күндері, өңір, органик). Конструкторға 11 параметрді ретімен беру қиын: `new ProductEntity(farmer, cat, region, "Қызанақ", 600, 500, true, 10, null, null, null)` — қайсысы баға, қайсысы қалдық?

**Шешім:** өнімді қадамдап, әр өрісті **атымен** толтырамыз. Барлық тексеру `build()` ішінде бір жерде: дұрыс емес өнім мүлде жасалмайды.

**Файлдар:** [`catalog/persistence/ProductEntity.java`](../backend/src/main/java/kz/agromarket/catalog/persistence/ProductEntity.java) (`ProductEntity.Builder`) — `ProductService.create` және `DataSeeder` қолданады; домендік нұсқасы — [`catalog/ProductRequest.java`](../backend/src/main/java/kz/agromarket/catalog/ProductRequest.java)

```mermaid
classDiagram
    class ProductEntity {
        +builder(farmer, name) Builder
    }
    class Builder {
        +category(CategoryEntity) Builder
        +region(RegionEntity) Builder
        +price(BigDecimal) Builder
        +stock(BigDecimal) Builder
        +organic(boolean) Builder
        +wholesaleDiscount(BigDecimal) Builder
        +seasonalDiscount(percent, from, to) Builder
        +build() ProductEntity
    }
    ProductEntity *-- Builder : ішкі класс
    Builder ..> ProductEntity : build()
    ProductService ..> Builder : create()
```

```java
ProductEntity product = ProductEntity.builder(farmer, "Қызанақ")
        .category(vegetables)
        .price(600).stock(500)
        .wholesaleDiscount(10)          // міндетті емес
        .build();                       // мұнда тексеріледі: баға > 0, жеңілдік 0–100%, күндер ретімен
```

### Неге Builder? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| Ұзын конструктор (11 параметр) | Параметрлердің ретін шатастыру оңай, міндетті емес өрістерге `null` беру керек |
| Бос конструктор + сеттерлер | Объект аралық күйде дұрыс емес болады; тексеру бір жерде емес |
| Factory Method | Объектіні бір қадаммен жасайды — көп міндетті емес өріс мәселесін шешпейді |
| Lombok `@Builder` | Кодты жасырады, `build()` ішіне тексеру қосу ыңғайсыз; қорғауда түсіндіру қиын |

**Тест:** `ProductBuilderTest`, `CatalogTest`

---

## 3. Decorator

**Тобы:** Structural (құрылымдық)

**Мәселе:** бағаға бірнеше жеңілдік қолданылуы мүмкін: көтерме (50 кг-нан), маусымдық, промокод. Олар кез келген комбинацияда кездеседі. Мұрагерлікпен жасасақ, әр комбинацияға бөлек класс керек: `WholesalePrice`, `WholesaleSeasonalPrice`, `WholesaleSeasonalPromoPrice`... — класс саны тым көбейеді.

**Шешім:** әр жеңілдік — бағаны «орайтын» бөлек класс. Декораторлар бір-бірін кез келген ретте орай алады.

**Файлдар:** [`pricing/`](../backend/src/main/java/kz/agromarket/pricing/) — `PriceComponent`, `BasePrice`, `PriceDecorator`, `WholesaleDiscount`, `SeasonalDiscount`, `PromoCodeDiscount`

```mermaid
classDiagram
    class PriceComponent {
        <<interface>>
        +calculate() BigDecimal
        +breakdown() List~Discount~
    }
    class BasePrice {
        -pricePerKg
        -quantityKg
        +calculate()
    }
    class PriceDecorator {
        <<abstract>>
        #inner PriceComponent
        +calculate()
        #apply(price)*
    }
    class WholesaleDiscount
    class SeasonalDiscount
    class PromoCodeDiscount
    PriceComponent <|.. BasePrice
    PriceComponent <|.. PriceDecorator
    PriceDecorator o-- PriceComponent : inner
    PriceDecorator <|-- WholesaleDiscount
    PriceDecorator <|-- SeasonalDiscount
    PriceDecorator <|-- PromoCodeDiscount
```

```java
PriceComponent price = new BasePrice(pricePerKg, 60);      // 36 000 ₸
price = new WholesaleDiscount(price, 60, 10);              // −10% → 32 400 ₸
price = new SeasonalDiscount(price, offer, today);         // −5%  → 30 780 ₸
price = new PromoCodeDiscount(price, promo);               // −10% → 27 702 ₸
```

**SOLID:** Open/Closed — жаңа жеңілдік қосу үшін бар кластар өзгермейді, бір жаңа декоратор жазылады.

### Неге Decorator? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| Бір әдісте `if/else` | Әр жаңа жеңілдік — әдісті өзгерту; жеңілдіктердің реті мен комбинациялары араласып кетеді |
| Мұрагерлік (`WholesaleSeasonalPromoPrice`) | 3 жеңілдікке 2³ = 8 класс керек, 4 жеңілдікке — 16 |
| Strategy | Бір уақытта **бір** стратегия таңдалады, ал бізде жеңілдіктер **бірге** қолданылып, бірінің үстіне бірі оралады |
| Chain of Responsibility | Тізбек сұранысты өңдейді немесе тоқтатады; бізге әр қабат бағаны өзгертіп, келесіге беруі және өз жолын (`breakdown`) қосуы керек |

**Тест:** `CartAndPricingTest`, `ShoppingCartServiceTest`, `CheckoutServiceTest`

---

## 4. Adapter

**Тобы:** Structural (құрылымдық)

**Мәселе:** әр төлем провайдерінің өз API-і бар. Stripe соманы тиынмен (`long`) қабылдайды және `PaymentIntent` қайтарады; қолма-қол төлемде сыртқы API мүлдем жоқ. `OrdersService` олардың әрқайсысына бейімделсе, күрделі әрі тәуелді болар еді.

**Шешім:** бір ортақ интерфейс `PaymentGateway`. Әр провайдерге адаптер жазамыз, ол провайдердің API-ін біздің интерфейске келтіреді.

**Файлдар:** [`payments/`](../backend/src/main/java/kz/agromarket/payments/) — `PaymentGateway`, `StripeAdapter`, `CashOnDeliveryAdapter`, `StripeClient`

```mermaid
classDiagram
    class PaymentGateway {
        <<interface>>
        +pay(PaymentRequest) PaymentResult
    }
    class StripeAdapter {
        -StripeClient client
        +pay(PaymentRequest) PaymentResult
    }
    class StripeClient {
        <<interface>>
        +createPaymentIntent(long, String, Map) PaymentIntent
    }
    class CashOnDeliveryAdapter {
        +pay(PaymentRequest) PaymentResult
    }
    PaymentGateway <|.. StripeAdapter
    PaymentGateway <|.. CashOnDeliveryAdapter
    StripeAdapter --> StripeClient : бейімдейді
```

```java
// StripeAdapter ішінде: біздің форматтан Stripe форматына
long minorUnits = request.amount().multiply(BigDecimal.valueOf(100)).longValueExact();
PaymentIntent intent = client.createPaymentIntent(minorUnits, "kzt", Map.of("orderId", id));
return new PaymentResult(success, Status.PAID, intent.id(), "stripe", null);
```

**SOLID:** Liskov Substitution — кез келген адаптер бірдей `PaymentResult` қайтарады, сондықтан Stripe-ты қолма-қол төлемге ауыстыру тапсырысты бұзбайды.

### Неге Adapter? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| SDK-ны сервисте тікелей шақыру | Stripe-тың тиынмен жұмысы, MinIO-ның `PutObjectArgs`-ы бизнес-логикаға араласады; тест үшін нақты Stripe/MinIO керек болады |
| Facade | Facade күрделі жүйені **жеңілдетеді**; бізге әртүрлі интерфейстерді **бір ортақ интерфейске келтіру** керек — бұл дәл Adapter-дің міндеті |
| Bridge | Абстракция мен іске асыруды бірге дамыту үшін; бізде бөтен дайын API бар, оны өзгерте алмаймыз |

Adapter жобада үш жерде: төлем (`PaymentGateway` ← Stripe, қолма-қол), файлдар (`FileStorage` ← MinIO) және сыртқы ауа райы API-ы (`WeatherProvider` ← `OpenMeteoAdapter`). Тесттерде MinIO орнына `InMemoryFileStorage` қойылады — сервистер айырмашылықты білмейді.

**Тест:** `OrdersTest`, `CheckoutServiceTest`, `ProductPhotoTest`, `AccountServiceTest`

---

## 5. Strategy

**Тобы:** Behavioral (мінез-құлықтық)

**Мәселе:** жеткізу құны тәсілге қарай әртүрлі формуламен есептеледі: өзі алып кету — тегін, қала ішінде — тұрақты баға, қалааралық — салмақ пен қашықтық бойынша. `if/else` тізбегімен жазсақ, әр жаңа тәсіл бар кодты өзгертеді.

**Шешім:** әр формула — бөлек стратегия класы. Қажетті стратегия жұмыс кезінде таңдалады.

**Файлдар:** [`delivery/`](../backend/src/main/java/kz/agromarket/delivery/) — `DeliveryCostStrategy`, `PickupStrategy`, `CityCourierStrategy`, `IntercityStrategy`

```mermaid
classDiagram
    class DeliveryCostStrategy {
        <<interface>>
        +title() String
        +calculate(weightKg, distanceKm) BigDecimal
    }
    class PickupStrategy
    class CityCourierStrategy
    class IntercityStrategy
    class OrdersService
    DeliveryCostStrategy <|.. PickupStrategy
    DeliveryCostStrategy <|.. CityCourierStrategy
    DeliveryCostStrategy <|.. IntercityStrategy
    OrdersService --> DeliveryCostStrategy : calculate()
```

| Стратегия | Формула |
|---|---|
| `PickupStrategy` | 0 ₸ |
| `CityCourierStrategy` | 1 500 ₸ |
| `IntercityStrategy` | 2 000 + салмақ × 30 + қашықтық × 15 |

### Неге Strategy? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| `switch (method)` формулалармен | Жаңа тәсіл — сервисті өзгерту; формулаларды бөлек тестілеу қиын |
| State | State-те объект **өзі** келесі күйге ауысады; жеткізу тәсілі ауыспайды — оны сатып алушы **сырттан таңдайды** |
| Decorator | Жеткізу құндары бір-бірін орамайды — тек біреуі қолданылады |

**Тест:** `OrdersTest`, `CheckoutServiceTest`

---

## 6. Chain of Responsibility

**Тобы:** Behavioral (мінез-құлықтық)

**Мәселе:** тапсырыс жасалмас бұрын бірнеше тәуелсіз тексеру керек: қойма, минималды салмақ, өңір, күдікті тапсырыс. Бәрін `OrdersService` ішіне жазсақ, ол үлкейеді және тексеруді қосу/алып тастау қиын болады.

**Шешім:** әр тексеру — тізбектің бір буыны. Буын тексереді: қате болса — тізбекті тоқтатып, түсінікті қате береді; бәрі дұрыс болса — келесі буынға береді.

**Файлдар:** [`orders/OrderCheck.java`](../backend/src/main/java/kz/agromarket/orders/OrderCheck.java), [`orders/OrderChecks.java`](../backend/src/main/java/kz/agromarket/orders/OrderChecks.java)

```mermaid
classDiagram
    class OrderCheck {
        <<abstract>>
        -OrderCheck next
        +setNext(OrderCheck) OrderCheck
        +handle(OrderDraft)
        #check(OrderDraft)*
    }
    class StockCheck
    class MinWeightCheck
    class RegionCheck
    class FraudCheck
    OrderCheck <|-- StockCheck
    OrderCheck <|-- MinWeightCheck
    OrderCheck <|-- RegionCheck
    OrderCheck <|-- FraudCheck
    OrderCheck --> OrderCheck : next
```

```mermaid
flowchart LR
    S[StockCheck] -->|өтті| M[MinWeightCheck] -->|өтті| R[RegionCheck] -->|өтті| F[FraudCheck] -->|өтті| OK([Тапсырыс жасалады])
    S -.->|қате| E1["«Алма» қоймада жеткіліксіз"]
    M -.->|қате| E2["Минималды салмақ — 5 кг"]
    R -.->|қате| E3["«Шымкент» өңіріне жеткізу жоқ"]
```

```java
OrderCheck first = new StockCheck();
first.setNext(new MinWeightCheck(5))
     .setNext(new RegionCheck(supportedRegions))
     .setNext(new FraudCheck(2000));
```

**SOLID:** Open/Closed — жаңа тексеру = жаңа класс + `setNext()`, `OrdersService` өзгермейді.

### Неге Chain of Responsibility? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| Бір үлкен `validate()` әдісі | Тексеруді қосу, алып тастау немесе ретін өзгерту үшін әдісті өзгерту керек; әр тексеруді бөлек тестілеу қиын |
| Decorator | Нәтижені орап өзгертеді; бізге «өтті — келесіге бер / өтпеді — тоқта» шешімі керек |
| Observer | Барлық тыңдаушы қатар хабар алады және тоқтата алмайды; бізге **ретімен** және **бірінші қатеде тоқтау** керек |

**Жобада екінші рет:** US-01 — Spring Security өзі сүзгілер тізбегі (Chain of Responsibility). Біз оған өз буынымызды қостық: `JwtAuthenticationFilter` токенді тексеріп, `chain.doFilter(...)` арқылы келесі буынға береді.

**Тест:** `OrdersTest`, `CheckoutServiceTest`

---

## 7. Observer

**Тобы:** Behavioral (мінез-құлықтық) · **User story:** US-02, US-11, US-12, US-13, US-14

**Мәселе:** тапсырыс төленгенде 3 тәуелсіз әрекет орындалуы керек: қалдықты азайту, фермер мен сатып алушыға хабарлама, сату статистикасын жинау. `CheckoutService` оларды тікелей шақырса, ол `catalog`, `notifications`, `analytics` модульдеріне тәуелді болады, ал әр жаңа әрекет сервисті өзгертеді.

**Шешім:** сервис тек оқиға жариялайды (`OrderPaidEvent`). Қызығатын тыңдаушылар оған алдын ала жазылады және өздері әрекет етеді. Жариялаушы тыңдаушыларды білмейді.

**Файлдар:** [`common/EventBus.java`](../backend/src/main/java/kz/agromarket/common/EventBus.java), `catalog/application/StockListener`, `notifications/application/*Listener`, `analytics/application/SalesStatsListener`

```mermaid
classDiagram
    class EventBus {
        +subscribe(Class, Consumer)
        +publish(Object)
    }
    class CheckoutService {
        -markPaid(order)
    }
    class StockListener {
        -onOrderPaid() қалдық азаяды
    }
    class OrderNotificationListener {
        -onOrderPaid() хабарлама
    }
    class SalesStatsListener {
        -onOrderPaid() статистика
    }
    CheckoutService --> EventBus : publish(OrderPaidEvent)
    EventBus --> StockListener
    EventBus --> OrderNotificationListener
    EventBus --> SalesStatsListener
```

| Оқиға | Кім жариялайды | Тыңдаушылар | User story |
|---|---|---|---|
| `OrderPaidEvent` | `CheckoutService` | `StockListener`, `OrderNotificationListener`, `SalesStatsListener` | US-11, US-12 |
| `FarmerVerifiedEvent` | `AccountService` | `FarmerVerificationListener` | US-02 |
| `ReviewCreatedEvent` | `ReviewService` | `ReviewNotificationListener` | US-13 |
| `DeliveryStatusChangedEvent` | `DeliveryService` | `DeliveryNotificationListener` | US-14 |

`EventBus` синхронды: тыңдаушылар төлеммен **бір транзакцияда** орындалады — бірі қате берсе, бәрі кері қайтарылады.

### Неге Observer? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| Сервисте тікелей шақыру (`stock.decrease(); notify(); stats.add();`) | Сервис 3 модульге тәуелді; SMS қосу үшін төлем кодын өзгерту керек |
| Mediator | Компоненттер арасындағы **екі жақты** байланысты басқарады; бізде бір бағытты «болды — хабарла» жеткілікті |
| Хабар брокері (Kafka, RabbitMQ) | Бір қосымша (монолит) үшін артық инфрақұрылым; синхронды EventBus-та транзакция мен rollback қарапайым |

**Тест:** `CheckoutServiceTest`, `SalesStatsTest`, `ReviewTest`, `DeliveryTest`, `AccountServiceTest`

---

## 8. State

**Тобы:** Behavioral (мінез-құлықтық) · **User story:** US-14

**Мәселе:** жеткізу мәртебесі тек белгілі ретпен ауысуы керек: `NEW → ASSIGNED → PICKED_UP → DELIVERED`. Курьер алмаған тапсырысты «жеткізілді» деуге немесе жеткізілгенін қайта алуға болмайды. `if (status == ... && action == ...)` тексерулері сервистің бәріне тарап кетер еді.

**Шешім:** әр мәртебе өзі қай мәртебеге ауыса алатынын біледі. Java-да мұны `enum` арқылы жазамыз: әр мән тек өзіне рұқсат етілген әдісті қайта анықтайды, қалғандары 409 қатесін береді.

**Файлдар:** [`orders/DeliveryStatus.java`](../backend/src/main/java/kz/agromarket/orders/DeliveryStatus.java), `SubOrderEntity.assignTo / pickUp / deliver / handOver`, `DeliveryService`

```mermaid
stateDiagram-v2
    [*] --> NEW : тапсырыс төленді
    NEW --> ASSIGNED : assign() — курьер алды
    ASSIGNED --> PICKED_UP : pickUp() — фермерден алды
    PICKED_UP --> DELIVERED : deliver() — жеткізді
    NEW --> DELIVERED : handOver() — өзі алып кетті
    DELIVERED --> [*]
```

| Мәртебе | Рұқсат етілген әрекет | Қалғандары |
|---|---|---|
| `NEW` | `assign()`, `handOver()` | 409 |
| `ASSIGNED` | `pickUp()` | 409 |
| `PICKED_UP` | `deliver()` | 409 |
| `DELIVERED` | — (соңғы күй) | 409 |

Әр ауысудан кейін `DeliveryStatusChangedEvent` жарияланады — сатып алушыға хабарламаны Observer тыңдаушысы жібереді.

### Неге State? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| `if (status == X && action == Y)` тексерулері | Ережелер бірнеше сервиске тарайды; жаңа мәртебе қосылса — бәрін қайта тексеру керек |
| Strategy | Стратегияны сырттан таңдайды; State-те объект **өзі** келесі күйге ауысады |
| Рұқсат кестесі `Map<Status, Set<Status>>` | Жұмыс істейді, бірақ әр әрекеттің (`pickUp`, `deliver`) өз әдісі мен түсінікті қатесі болмайды |

**Тест:** `DeliveryTest`

---

## 9. Specification

**Тобы:** Enterprise паттерн (Domain-Driven Design, Evans/Fowler; құрылымы — Composite) · **User story:** US-04

**Мәселе:** каталогта 7 сүзгі бар (санат, өңір, органик, баға «бастап/дейін», атауы, фермер), кез келгені бос болуы мүмкін және бәрі бірге қолданылады. Әр комбинацияға бөлек әдіс жазу мүмкін емес.

**Шешім:** әр сүзгі — бөлек шарт (`Predicate`). Тек берілген сүзгілер `AND` арқылы бір шартқа жиналады, ал «тек расталған фермерлер» шарты әрқашан қосылады. Spring Data оны бір SQL сұрауына айналдырады, пагинациямен бірге.

**Файл:** [`catalog/persistence/ProductSpecifications.java`](../backend/src/main/java/kz/agromarket/catalog/persistence/ProductSpecifications.java)

```mermaid
classDiagram
    class Specification~ProductEntity~ {
        <<interface>>
        +toPredicate(root, query, cb) Predicate
    }
    class ProductSpecifications {
        +catalog(Filter) Specification
    }
    class Filter {
        <<record>>
        category, region, organic, minPrice, maxPrice, q, farmerId
    }
    ProductSpecifications ..> Specification : жасайды
    ProductSpecifications ..> Filter
    ProductService --> ProductSpecifications
```

### Неге Specification? Басқа нұсқалар

| Нұсқа | Неге таңдамадық |
|---|---|
| Әр комбинацияға репозиторий әдісі (`findByCategoryAndRegionAndOrganic…`) | 5 сүзгінің өзіне 2⁵ = 32 әдіс керек |
| JPQL жолын қолмен құрау (`"... and region = " + x`) | SQL injection қаупі, бос орын мен `and` қателері оңай |
| Бәрін жүктеп, Java-да сүзу | 10 000 өнім жадқа жүктеледі, пагинация мағынасыз болады |

**Тексеру:** Swagger — `GET /api/products?category=Көкөніс&region=Алматы облысы&organic=true`

---

## SOLID принциптері

| Принцип | Жобадағы мысал |
|---|---|
| **S** — Single Responsibility | `CartService` тек себетті басқарады; бағаны `PricingService`, жеткізуді стратегиялар есептейді |
| **O** — Open/Closed | Жаңа жеңілдік — жаңа декоратор; жаңа тексеру — тізбектің жаңа буыны; жаңа жеткізу — жаңа стратегия |
| **L** — Liskov Substitution | `StripeAdapter` пен `CashOnDeliveryAdapter` бірін-бірі алмастыра алады: екеуі де `PaymentResult` қайтарады |
| **I** — Interface Segregation | `PriceComponent`, `DeliveryCostStrategy`, `PaymentGateway` — әрқайсысында тек 1–2 әдіс |
| **D** — Dependency Inversion | `CheckoutService` нақты кластарға емес, интерфейстер мен фабрикаларға тәуелді; тәуелділіктерді Spring DI береді (`config/DomainConfig.java`) |
