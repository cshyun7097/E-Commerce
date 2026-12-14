FROM node:22-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build
# vite preview가 /api 요청을 API_PROXY_TARGET으로 프록시
CMD ["npx", "vite", "preview", "--host", "0.0.0.0", "--port", "5173"]
