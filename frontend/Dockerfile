# syntax=docker/dockerfile:1

# Etapa 1: build do React (Vite).
FROM node:25-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
# Vazio = a API está na mesma origem (/api, pelo nginx abaixo). Só preencha se a API
# ficar em outro domínio: docker build --build-arg VITE_API_BASE_URL=https://api.exemplo.com
ARG VITE_API_BASE_URL=
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
RUN npm run build

# Etapa 2: nginx sem root servindo os arquivos e repassando /api para a API.
FROM nginxinc/nginx-unprivileged:stable-alpine
# Endereço interno da API; no docker compose o serviço se chama "app".
ENV API_UPSTREAM=http://app:8080 \
    NGINX_ENTRYPOINT_LOCAL_RESOLVERS=1
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=10s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1:8080/ || exit 1
