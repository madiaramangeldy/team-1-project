# 🌾 AgroMarket

[![CI](https://github.com/madiaramangeldy/team-1-project/actions/workflows/ci.yml/badge.svg)](https://github.com/madiaramangeldy/team-1-project/actions/workflows/ci.yml)
![Coverage](https://raw.githubusercontent.com/madiaramangeldy/team-1-project/badges/jacoco.svg)
![Branches](https://raw.githubusercontent.com/madiaramangeldy/team-1-project/badges/branches.svg)

Фермерлер өнімін сатып алушыларға, кафе мен дүкендерге **делдалсыз** сататын маркетплейс.

**Team 1** · Frameworks + Application Development Based on Design Patterns · 2026

---

## 1. Жоба туралы

AgroMarket — фермер мен сатып алушыны тікелей байланыстыратын веб-платформа. Фермер верификациядан өтіп, өнімін жариялайды. Сатып алушы (жеке тұлға, кафе, дүкен) бірнеше фермердің өнімін бір тапсырыспен алады. Курьер жеткізеді, ал модератор фермерлерді тексереді.

## 2. Мәселе және шешім

| Мәселе | Шешім |
|---|---|
| Өнім бірнеше делдал арқылы өтеді: фермер аз алады, сатып алушы көп төлейді | Фермер мен сатып алушы тікелей сауда жасайды |
| Сатып алушы өнімге сенбейді: кімнен, қай өңірден келгені белгісіз | Фермерді құжатпен верификациялау, пікірлер мен рейтинг |
| Кафе мен дүкендерге көтерме сатып алу қиын | 50 кг-нан көтерме баға, маусымдық жеңілдік, промокод |
| Фермер қай өнімге сұраныс бар екенін білмейді | Сату дашборды: түсім, топ өнімдер, апталық график |
| Тапсырыстың қай жерде екені белгісіз | Жеткізу кезеңдері және әр қадам туралы хабарлама |

## 3. Мүмкіндіктер (14 user story)

| Рөл | Не істей алады |
|---|---|
| Сатып алушы | Каталогты сүзу және іздеу, себет, жеңілдіктер, промокод, жеткізу тәсілі, карта/қолма-қол төлем, жеткізуді бақылау, пікір |
| Фермер | Тіркелу және верификация құжаты, өнім CRUD + фото, тапсырыстар, сату дашборды, өңір ауа райы |
| Курьер | Тапсырысты алу → фермерден алу → жеткізу, қолма-қол төлемді растау |
| Модератор | Фермер құжатын тексеру, растау немесе бас тарту |

Толық талаптар: [SRS.md](docs/SRS.md).

## 4. Технологиялар

| Қабат | Технология |
|---|---|
| Backend | Java 17, Spring Boot 3.3, Spring Security (JWT), Spring Data JPA |
| Дерекқор | PostgreSQL 16, Flyway (V1–V3 миграциялары) |
| Файлдар | MinIO (S3-үйлесімді) |
| Сыртқы API | Open-Meteo — ауа райы |
| Frontend | React 18, Vite, nginx |
| API құжаттамасы | springdoc-openapi (Swagger UI) |
| Тесттер | JUnit 5, Mockito, Testcontainers, JaCoCo |
| DevOps | Docker Compose, GitHub Actions (Checkstyle, тесттер, Docker образы) |

## 5. Архитектура

Модульдік монолит. Әр модуль `web → application → persistence` қабаттарына бөлінген, модульдер оқиғалар арқылы байланысады.

```
React (nginx :3000) ──/api──▶ Spring Boot (:8080) ──▶ PostgreSQL 16
                                   │  ├──▶ MinIO (құжаттар, фотолар)
                                   │  └──▶ Open-Meteo (ауа райы, сыртқы API)
```

Толығырақ: [ARCHITECTURE.md](docs/ARCHITECTURE.md) (C4, қабаттар, қауіпсіздік) · [ER-диаграмма](docs/ER.md) · [ADR — шешімдер журналы](docs/adr/README.md).

## 6. Design Patterns және SOLID

**9 паттерн**, әр user story-де кемінде біреуі бар:

| Тобы | Паттерндер |
|---|---|
| Creational | Factory Method (жеткізу, төлем), Builder (өнім) |
| Structural | Decorator (баға және жеңілдіктер), Adapter (Stripe, MinIO, Open-Meteo) |
| Behavioral | Strategy (жеткізу құны), Chain of Responsibility (тапсырыс тексерулері, JWT сүзгісі), Observer (оқиғалар), State (жеткізу мәртебесі) |
| Enterprise | Specification (каталог сүзгісі) |

Әр паттерннің мәселесі, UML диаграммасы, кодтағы файлы және **«неге дәл осы паттерн»** түсіндірмесі, сондай-ақ SOLID мысалдары: [PATTERNS.md](docs/PATTERNS.md).

## 7. Іске қосу

Талап: Docker Desktop.

```bash
git clone https://github.com/madiaramangeldy/team-1-project.git
cd team-1-project
docker compose up --build
```

| Не | Мекенжай |
|---|---|
| Сайт | http://localhost:3000 |
| Swagger | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/api/health |
| MinIO консолі | http://localhost:9001 |

Баптаулар (`JWT_SECRET`, дерекқор, MinIO) — [.env.example](.env.example). Демо деректер алғашқы іске қосуда өзі жасалады.

**Демо аккаунттар** (құпиясөз `secret123`): `cafe@mail.kz` — сатып алушы, `aidar@farm.kz` — фермер, `courier@agromarket.kz` — курьер, `admin@agromarket.kz` — модератор.

## 8. API

46 REST эндпоинт, барлығы Swagger-де сипаттамасымен. Бірыңғай JSON қате форматы, валидация, тізімдерде пагинация, JWT + рөлдер.

Анықтамалық: [API.md](docs/API.md).

## 9. Тестілеу

| Түрі | Саны | Не тексереді |
|---|---|---|
| Unit | 96 | Бизнес-логика және әр паттерн (JUnit 5 + Mockito) |
| Integration | 21 | API + Security + нақты PostgreSQL (Testcontainers) + Flyway |
| E2E сценарий | 2 | Толық жол HTTP арқылы: тапсырыс → төлем → жеткізу → пікір |

```bash
cd backend
mvn verify          # Docker жұмыс істеп тұруы керек (Testcontainers)
```

Код жабу есебі: `backend/target/site/jacoco/index.html`. CI-де әр іске қосудың Summary бетінде пайыз көрінеді, HTML есеп `coverage-report` артефактісінде.

## 10. Команда және құжаттама

| Қатысушы | Рөлі | Жауапты бөлігі |
|---|---|---|
| Мадияр | Team Lead / Architect | Архитектура, паттерндер, code review |
| Қуаныш | Backend Developer | Auth, каталог, тапсырыс, төлем |
| Нұрболат | Frontend Developer | React клиенті |
| Димаш | QA & DevOps Engineer | Docker, CI, тесттер |
| Нұрай | Business Analyst / Technical Writer | SRS, құжаттама |

| Құжат | Мазмұны |
|---|---|
| [SRS.md](docs/SRS.md) | Талаптар, 14 user story, қабылдау критерийлері |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | C4, қабаттар, қауіпсіздік |
| [PATTERNS.md](docs/PATTERNS.md) | 9 паттерн, UML, SOLID |
| [ER.md](docs/ER.md) | Дерекқор схемасы |
| [adr/](docs/adr/README.md) | 5 архитектуралық шешім |
| [API.md](docs/API.md) | REST API анықтамалығы |
| [USER_GUIDE.md](docs/USER_GUIDE.md) | Пайдаланушы нұсқаулығы |
