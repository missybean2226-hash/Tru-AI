FROM node:22-slim
ENV NODE_ENV=production
WORKDIR /worker
COPY package.json ./
RUN npm install --omit=dev --no-audit --no-fund
COPY worker.mjs ./
CMD ["node", "worker.mjs"]
