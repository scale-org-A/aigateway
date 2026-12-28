FROM harbor.ncsol.co.kr/heimdal/gradle-builder:17-v1 AS builder
WORKDIR /app

COPY build.gradle ./
COPY src/ ./src/

RUN gradle clean build -x test --stacktrace --info

# Kaniko 와일드카드 에러 원천 차단
# 1단계에서 불필요한 plain.jar를 삭제하고, 실행용 jar를 app.jar로 확정 짓습니다.
RUN rm -f build/libs/*-plain.jar && mv build/libs/*.jar app.jar

FROM harbor.ncsol.co.kr/heimdal/eclipse-temurin:17-jre-jammy
WORKDIR /app

# 와일드카드(*) 없이 1:1로 깔끔하게 단일 파일 복사 (Kaniko 에러 완전 해결)
COPY --from=builder /app/app.jar ./

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]