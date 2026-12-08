# syntax=docker/dockerfile:1
# 1) 빌드: 실행 가능한 jar (테스트는 DB가 필요해 이미지 빌드에서는 제외)
FROM eclipse-temurin:17-jdk-noble AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew
COPY src src
RUN --mount=type=cache,target=/root/.gradle ./gradlew bootJar --no-daemon \
 && cp build/libs/*.jar app.jar

# 2) 실행: JRE만 포함, root가 아닌 uid 1000 (EFS Access Point uid와 같음)
#    SPRING_PROFILES_ACTIVE 등 환경별 설정은 Deployment에서 지정합니다.
FROM eclipse-temurin:17-jre-noble
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
USER 1000:1000
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
