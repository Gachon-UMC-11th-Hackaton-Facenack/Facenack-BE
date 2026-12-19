# 1단계: 빌드 (테스트는 CI/로컬에서 돌리고 여기서는 jar만 만든다)
# EC2(t3.micro)는 메모리가 작아서 이 빌드는 노트북에서 하고 이미지만 옮긴다 (docker-compose.yml 참고)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# 의존성 캐시를 위해 gradle 설정을 먼저 복사
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew dependencies --no-daemon > /dev/null

COPY src src
RUN ./gradlew bootJar --no-daemon -x test

# 2단계: 실행
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Asia/Seoul

RUN useradd --system --uid 1001 spring
COPY --from=build /app/build/libs/*-SNAPSHOT.jar app.jar
USER spring

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
