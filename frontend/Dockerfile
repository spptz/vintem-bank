# syntax=docker/dockerfile:1

# ---------- 1ª fase: gera os arquivos do site ----------
FROM node:24-alpine AS build
WORKDIR /app

# Primeiro só a lista de dependências: enquanto ela não mudar, o Docker reaproveita o npm ci pronto.
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci

COPY . .
RUN npm run build

# ---------- 2ª fase: o servidor web ----------
# O Caddy entrega o site, repassa /api para a API e cuida do certificado HTTPS sozinho.
FROM caddy:2
COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist /srv

# Liga a imagem ao repositório na página do GitHub.
LABEL org.opencontainers.image.source=https://github.com/spptz/vintem-bank
