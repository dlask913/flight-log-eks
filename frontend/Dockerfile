# syntax=docker/dockerfile:1
# 1) 빌드: Quasar SPA → dist/spa
#    postinstall(quasar prepare)이 프로젝트 설정 파일을 필요로 해 전체를 먼저 복사하고, npm 캐시로 속도를 보완합니다.
FROM node:24-alpine AS build
WORKDIR /app
COPY . .
RUN --mount=type=cache,target=/root/.npm npm ci && npm run build

# 2) 실행: 정적 파일만 nginx로 서빙 (root가 아닌 사용자, 8080 포트)
#    라우터가 hash 모드라 SPA 대체(try_files) 설정은 필요 없습니다.
FROM nginxinc/nginx-unprivileged:stable-alpine
COPY --from=build /app/dist/spa /usr/share/nginx/html
EXPOSE 8080
