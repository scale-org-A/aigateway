# AI Gateway

여러 AI 서비스 제공자(OpenAI, Google Gemini, Anthropic Claude)에 대한 통합 진입점을 제공하는 **리액티브 AI 게이트웨이**입니다.
사용자 인증, API 키 관리, 모델 라우팅, 토큰 사용 추적, RAG 기반 QA를 단일 게이트웨이에서 처리합니다.

---

## 목차

- [서비스 목적 및 핵심 기능](#서비스-목적-및-핵심-기능)
- [기술 스택](#기술-스택)
- [서비스 구조도](#서비스-구조도)
- [로컬 실행 가이드](#로컬-실행-가이드)

---

## 서비스 목적 및 핵심 기능

### 목적

클라이언트가 OpenAI, Gemini, Claude 등 다양한 AI 서비스를 **단일 API 인터페이스**로 사용할 수 있도록 하는 제어 플레인입니다.
사용자별 접근 권한, API 키 암호화 관리, 성능 기반 모델 자동 선택, 토큰 과금 추적을 중앙에서 처리합니다.

### 핵심 기능

| 기능 | 설명 |
|------|------|
| **멀티 AI 프로바이더 라우팅** | OpenAI / Google Gemini / Anthropic Claude를 단일 엔드포인트로 통합 |
| **스트리밍 응답** | Server-Sent Events(SSE) 기반 실시간 토큰 스트리밍 |
| **사용자 인증 & 접근 제어** | `X-API-Key` 헤더 기반 사용자 API 키 검증 및 서비스별 권한 확인 |
| **암호화된 API 키 관리** | AI 서비스 API 키를 암호화하여 저장, 요청 시 복호화 사용 |
| **성능 기반 모델 자동 선택** | 지연시간(60%) + 비용(40%) 기반 점수로 최적 모델 자동 선택 |
| **RAG QA 지원** | Langchain 연동을 통한 대화 맥락 관리 및 문서 기반 QA |
| **토큰 사용량 추적** | 입력/출력/캐시 토큰을 Redis Stream으로 발행, 과금 처리 |
| **임베딩 생성** | 텍스트 임베딩 벡터 생성 엔드포인트 제공 |
| **다단계 캐싱** | Redis(분산 캐시) + Caffeine(인메모리 캐시) 이중 캐싱 |
| **관찰성(Observability)** | Prometheus 메트릭, OpenTelemetry 분산 추적, Logstash 구조화 로깅 |
| **프롬프트 관리** | 관리자/포털 수준 프롬프트 템플릿 주입 |
| **API 키 헬스 트래킹** | AI 서비스 API 키별 성공/실패 추적 및 자동 로테이션 |
| **Multimodal 지원** | Base64 이미지 포함 멀티파트 요청 처리 |

### API 엔드포인트

```
POST /api/ai/{aiServiceName}/chat/stream      - AI 채팅 스트리밍 (SSE)
POST /api/ai/{aiServiceName}/embedding/request - 텍스트 임베딩 생성
GET  /actuator/health                          - 헬스 체크
GET  /actuator/prometheus                      - Prometheus 메트릭
```

---

## 기술 스택

### Core

| 분류 | 기술 | 버전 |
|------|------|------|
| Language | Java | 17 |
| Framework | Spring Boot | 3.4.10 |
| Reactive | Spring WebFlux (Project Reactor) | - |
| Build | Gradle | 8.14.3 |

### 인프라

| 분류 | 기술 | 용도 |
|------|------|------|
| Cache | Redis (Reactive) | 분산 캐시, Pub/Sub, Stream |
| Cache | Caffeine | 인메모리 로컬 캐시 |
| AI Integration | Langchain | RAG 대화 맥락 관리 |

### AI 서비스

| 프로바이더 | 지원 기능 |
|-----------|-----------|
| OpenAI | Chat Streaming, Embedding, Responses API |
| Google Gemini | Chat Streaming, Embedding |
| Anthropic Claude | Chat Streaming (Web Search 포함) |

### 관찰성 (Observability)

| 분류 | 기술 | 용도 |
|------|------|------|
| Metrics | Micrometer + Prometheus | 토큰 사용량, 요청 수, 에러율 |
| Tracing | OpenTelemetry (OTLP) | 분산 추적 |
| Logging | Logstash Logback Encoder | 구조화 JSON 로그 → Elasticsearch |

### 보안 & 기타

| 분류 | 기술 |
|------|------|
| JWT | JJWT 0.12.5 |
| 환경변수 | Spring DotEnv |
| 코드 생성 | Lombok |
| 컨테이너 | Docker (Multi-stage, eclipse-temurin:17-jre) |
| CI/CD | GitLab CI + Kaniko + Harbor Registry |

---

## 서비스 구조도

```mermaid
flowchart TD
    Client([클라이언트])

    subgraph Gateway["AI Gateway (Spring WebFlux, Port: 9002)"]
        direction TB

        subgraph Filters["Web Filter Chain"]
            AF[AuthFilter\nX-API-Key 검증]
            TF[TransactionIdFilter\nTraceID 부여]
        end

        subgraph Controllers["Controllers"]
            AC["AIController\nPOST /api/ai/{service}/chat/stream"]
            EC["EmbeddingController\nPOST /api/ai/{service}/embedding/request"]
        end

        subgraph Orchestration["요청 오케스트레이션"]
            ROS[RequestOrchestrationService\n사용자 스냅샷 로드 / 키 선택 / 모델 라우팅]
            VS[ValidationService\nUAK 검증 / 토큰 잔액 확인]
            KS[KeySelectionService\nAPI 키 선택 및 복호화]
            RS[RouteSelectionService\n성능 기반 모델 자동 선택]
        end

        subgraph Core["Core 서비스"]
            AGS[AIGatewayService\n요청 흐름 조율 / 프롬프트 주입]
            CVS[ConverterService\n요청/응답 포맷 변환]
            ASA[AiServiceAdapter\nHTTP 호출 / SSE 스트리밍]
            PS[PromptService\n프롬프트 템플릿 주입]
        end

        subgraph Support["지원 서비스"]
            TS[TokenService\n토큰 사용량 Redis Stream 발행]
            HS[HistoryService\n채팅 이력 Logstash 전송]
            MR[AiMetricRecorder\nPrometheus 메트릭 기록]
        end

        subgraph Cache["캐싱 레이어"]
            CS[CacheService\nCaffeine 인메모리 캐시]
            SS[SnapshotService\n사용자/서비스 스냅샷 생성]
        end
    end

    subgraph External["외부 AI 서비스"]
        OAI[OpenAI API]
        GEM[Google Gemini API]
        CLA[Anthropic Claude API]
    end

    subgraph Infra["인프라"]
        RD[(Redis\nCache / Stream / Pub-Sub)]
        LC[Langchain Service\nRAG 대화 맥락]
        LS[Logstash → Elasticsearch\n구조화 로그]
        PM[Prometheus\n메트릭 수집]
        OT[OpenTelemetry Collector\n분산 추적]
    end

    Client -->|"X-API-Key 헤더"| AF
    AF --> TF
    TF --> AC
    TF --> EC

    AC --> ROS
    EC --> ROS

    ROS --> VS
    ROS --> KS
    ROS --> RS
    ROS --> SS

    SS <-->|"스냅샷 조회"| CS
    CS <-->|"Pub-Sub 캐시 갱신"| RD

    ROS --> AGS
    AGS --> PS
    AGS --> CVS
    AGS --> LC
    CVS --> ASA

    ASA -->|"SSE 스트리밍"| OAI
    ASA -->|"SSE 스트리밍"| GEM
    ASA -->|"SSE 스트리밍"| CLA

    ASA -->|"스트림 청크"| Client

    AGS --> TS
    AGS --> HS
    AGS --> MR

    TS -->|"Token 이벤트"| RD
    HS --> LS
    MR --> PM
    AGS -->|"TraceID"| OT
```

### 요청 처리 흐름

```
클라이언트 요청
    │
    ▼
[AuthFilter] X-API-Key 검증
    │
    ▼
[TransactionIdFilter] TraceID/SpanID 부여 → MDC 설정
    │
    ▼
[AIController] 요청 수신
    │
    ▼
[RequestOrchestrationService]
    ├─ 사용자 스냅샷 로드 (CacheService)
    ├─ UAK(사용자 API 키) 검증
    ├─ AI 서비스 스냅샷 로드
    ├─ 모델 선택 (성능 기반 or 사용자 지정)
    └─ AI API 키 선택 및 복호화
    │
    ▼
[AIGatewayService]
    ├─ 프롬프트 주입 (PromptService)
    ├─ RAG 컨텍스트 로드 (LangchainClient) - QA 모드시
    └─ 요청 변환 및 전달 (ConverterService → AiServiceAdapter)
    │
    ▼
[AI Provider] SSE 스트리밍 응답
    │
    ├─ 클라이언트에 청크 전달 (SSE)
    ├─ 토큰 사용량 발행 (Redis Stream)
    ├─ 이력 저장 (Logstash)
    └─ 메트릭 기록 (Prometheus)
```

---

## 로컬 실행 가이드

### 사전 요구사항

- **Java 17** 이상
- **Redis** (로컬 또는 원격, 기본값: `192.168.0.100:6379`)
- **Langchain Service** (RAG 기능 사용 시)
- **Gradle** 8.14.3 (Gradle Wrapper 포함으로 별도 설치 불필요)

### 1. 프로젝트 클론

```bash
git clone <repository-url>
cd aigateway
```

### 2. 환경 변수 설정

프로젝트 루트에 `.env` 파일을 생성합니다.

```env
# Redis 연결 (application-local.yml 기본값: 192.168.0.100:6379)
REDIS_HOST=192.168.0.100
REDIS_PORT=6379
REDIS_PASSWORD=your_redis_password

# Langchain 서비스 URL (RAG 사용 시)
LANGCHAIN_BASE_URL=http://localhost:8080
```

> `application-local.yml`에 하드코딩된 기본값이 있으므로, 동일한 환경이라면 `.env` 없이도 실행 가능합니다.

### 3. 빌드

```bash
./gradlew build -x test
```

### 4. 로컬 프로파일로 실행

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

또는 JAR 직접 실행:

```bash
java -jar build/libs/aigateway-*.jar --spring.profiles.active=local
```

서버가 **`http://localhost:9002`** 에서 기동됩니다.

### 5. 동작 확인

**헬스 체크:**
```bash
curl http://localhost:9002/actuator/health
```

**AI 채팅 스트리밍 요청:**
```bash
curl -X POST http://localhost:9002/api/ai/{aiServiceName}/chat/stream \
  -H "Content-Type: application/json" \
  -H "X-API-Key: your-user-api-key" \
  -H "X-Transaction-Id: test-transaction-001" \
  -H "Accept: text/event-stream" \
  -d '{
    "content": "안녕하세요",
    "modelCode": "gpt-4o"
  }'
```

**Prometheus 메트릭 확인:**
```bash
curl http://localhost:9002/actuator/prometheus
```

### 6. 로컬 프로파일 주요 설정 (`application-local.yml`)

| 설정 | 값 |
|------|-----|
| 포트 | `9002` |
| Redis | `192.168.0.100:6379` |
| 로그 레벨 | `DEBUG` (컨트롤러/서비스) |
| OTLP 엔드포인트 | `http://localhost:4318/v1/traces` |
| Prometheus | 활성화 (percentile 히스토그램 포함) |
| 캐시 초기화 | 강제 덮어쓰기 활성화 |

### 7. 프로파일 목록

| 프로파일 | 포트 | 용도 |
|---------|------|------|
| `local` | 9002 | 로컬 개발 환경 |
| `develop` | 9001 | 팀 개발 서버 (기본값) |
| `prod` | 9001 | 운영 환경 (파일 로깅, graceful shutdown) |

---

## 빌드 정보

| 항목 | 버전 |
|------|------|
| Gradle | 8.14.3 |
| Spring Boot | 3.4.10 |
| Java | 17 |
