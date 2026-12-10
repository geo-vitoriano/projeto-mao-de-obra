# Frontend (Vue.js) servido pelo Nginx, que também faz o proxy para a API.

# ---- Estágio 1: build ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# ---- Estágio 2: Nginx sem root ----
# Imagem oficial, linha estável (recebe as correções do Nginx primeiro).
FROM nginx:1.30-alpine

# Correções de segurança do Alpine publicadas depois da imagem base (o Trivy barra HIGH/CRITICAL).
# O pipeline muda o APK_CACHE_BUST a cada execução, para esta camada não vir do cache.
# Depois, prepara o Nginx para rodar com o usuário "nginx" em vez de root (o Trivy barra container como root):
# PID em /tmp, sem a diretiva "user" e com o cache do Nginx pertencendo ao usuário.
ARG APK_CACHE_BUST=1
RUN apk upgrade --no-cache \
    && sed -i -e 's|^pid .*|pid /tmp/nginx.pid;|' -e '/^user /d' /etc/nginx/nginx.conf \
    && chown -R nginx:nginx /var/cache/nginx
USER nginx

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8080/ > /dev/null || exit 1
