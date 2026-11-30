# ---------- 1. Сборка: React → статикалық файлдар (dist/) ----------
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

# ---------- 2. Іске қосу: nginx статиканы береді, /api-ді backend-ке жібереді ----------
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
