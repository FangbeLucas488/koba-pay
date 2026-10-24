# Angular 22 dev server running on Node 24 LTS (no nginx for now)
FROM node:24-alpine
WORKDIR /app

# Install dependencies first to benefit from Docker layer caching
COPY package.json package-lock.json ./
RUN npm ci

COPY . .

EXPOSE 4200

# --host 0.0.0.0 is required so the dev server is reachable from outside the container
CMD ["npx", "ng", "serve", "--host", "0.0.0.0", "--port", "4200"]