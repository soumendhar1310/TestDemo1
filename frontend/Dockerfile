FROM node:22 AS build
WORKDIR /app
COPY backend/dev.env /app/backend/dev.env
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ /app/frontend/
RUN npm run build

FROM nginx:1.27-alpine
ARG BFF_HOST=bff
ENV BFF_HOST=${BFF_HOST}
ARG BACKEND_HOST=backend
ENV BACKEND_HOST=${BACKEND_HOST}
COPY frontend/nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/frontend/dist /usr/share/nginx/html
EXPOSE 80
