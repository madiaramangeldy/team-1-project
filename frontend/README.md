# AgroMarket — Frontend

React 18 + Vite, JavaScript, React Router.

## Іске қосу

Node.js 20+ керек. Backend (Spring Boot) 8080 портында жұмыс істеп тұруы керек.

```bash
cd frontend
npm install
npm run dev
```

Браузер: http://localhost:5173

Жоғарғы оң жақта **Backend: UP** жазуы болса — frontend backend-ке қосылған.

## Құрылымы

```
frontend/
├── src/
│   ├── api.js              # backend-пен байланыс, токен, қате өңдеу
│   ├── App.jsx             # беттер (маршруттар)
│   ├── components/
│   │   └── Layout.jsx      # мәзір + backend күйі
│   └── pages/
│       ├── CatalogPage.jsx   # US-04 каталог және сүзгілер
│       ├── LoginPage.jsx     # US-01 кіру
│       ├── RegisterPage.jsx  # US-01 тіркелу
│       └── CartPage.jsx      # US-05 себет
├── Dockerfile              # сборка → nginx
└── nginx.conf              # /api → backend
```

## Backend эндпоинттері

| Бет | Эндпоинт | Кім жасайды |
|---|---|---|
| Backend күйі | `GET /api/health` | ✅ дайын |
| Тіркелу | `POST /api/auth/register` | Қуаныш (27.11) |
| Кіру | `POST /api/auth/login` → `{ "token": "..." }` | Қуаныш (27.11) |
| Каталог | `GET /api/products?category=&region=&organic=` | Қуаныш (27.11) |
