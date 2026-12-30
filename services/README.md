## Backend

> 탑승 기록·사진 관리와 과거 날씨 조회를 독립적인 서비스로 구성한 Spring Boot 기반 MSA 백엔드입니다.

<br>

### 서비스 구성

| 서비스 | 담당 기능 | 데이터 저장소 |
| --- | --- | --- |
| `flight-record-service` | 게스트 생성·조회, 탑승 기록 생성·조회·삭제 | 전용 PostgreSQL DB |
| `media-service` | 사진 메타데이터, 파일 업로드·조회, 썸네일 생성·조회 | 전용 PostgreSQL DB + EFS |
| `weather-service` | 공항·날짜별 과거 날씨 조회, Open-Meteo 연동 | Pod별 Caffeine 메모리 캐시, DB·EFS 없음 |

<br>

### DB 구성

Flight Record와 Media는 같은 PostgreSQL 서버를 사용하더라도 DB를 분리합니다. 두 서비스의 테스트 역시 로컬 PostgreSQL의 별도 DB를 사용합니다. 
#### 프로필 구성

| 프로필 | flight-record-service DB | media-service DB | HTTP 포트 (Flight Record / Media / Weather) | 활성화 |
| --- | --- | --- | --- | --- |
| `local` | `flight_record_db` | `media_db` | 8081 / 8082 / 8084 | 프로필을 지정하지 않으면 기본 적용 |
| `prod` | 서비스별 `DB_URL`로 지정 | 서비스별 `DB_URL`로 지정 | 모두 기본 8080 | `SPRING_PROFILES_ACTIVE=prod` |
| `test` | `flight_record_test_db` | `media_test_db` | 현재 테스트는 실제 HTTP 서버를 열지 않음 | 통합 테스트의 `@ActiveProfiles("test")` |

`local`, `prod`, `test`를 동시에 활성화하지 않습니다. 각 서비스의 환경변수는 해당 서비스 프로세스에 설정합니다.

```text
src/main/resources/
├─ application.yml             # 공통 설정, 기본 프로필 local
├─ application-local.yml       # 로컬 PostgreSQL, 개발 포트
├─ application-prod.yml        # 운영 환경변수
└─ db/migration/V1__*.sql       # 서비스별 초기 스키마

src/test/resources/
└─ application-test.yml        # 테스트 전용 PostgreSQL
```

<br>

### 로컬 실행

AWS 없이 PC에서 실행할 수 있습니다. JDK 17과 `localhost:5432`에서 실행 중인 PostgreSQL이 필요합니다.

#### 1. DB 생성 (최초 1회)

`services` 디렉터리에서 실행합니다. PostgreSQL 설치 경로가 다르면 `psql.exe` 경로를 바꿉니다.

```powershell
& 'C:\Program Files\PostgreSQL\17\bin\psql.exe' `
  -h localhost -p 5432 -U postgres -d postgres -W `
  -f .\scripts\create-local-databases.sql
```

#### 2. 서비스 실행

서비스마다 터미널을 하나씩 열고 해당 디렉터리에서 실행합니다.

| 디렉터리 | 포트 | DB |
| --- | --- | --- |
| `flight-record-service` | 8081 | `flight_record_db` |
| `media-service` | 8082 | `media_db` |
| `weather-service` | 8084 | 없음 |

```powershell
.\gradlew.bat bootRun
```

- 프로필을 지정하지 않으면 `local`로 실행하며, 테이블은 Flyway가 자동으로 만듭니다.
- DB 계정의 기본값은 `postgres` / `postgres`입니다. 다르면 `bootRun` 전에 같은 터미널에서 설정합니다.

```powershell
$dbCredential = Get-Credential -UserName postgres -Message '로컬 PostgreSQL 접속 계정'
$env:DB_USERNAME = $dbCredential.UserName
$env:DB_PASSWORD = $dbCredential.GetNetworkCredential().Password
```

화면까지 보려면 [프론트엔드](../frontend/README.md#실행-방법)도 실행합니다.

<br>

### Weather 동작 방식

- DB와 API 키 없이 실행합니다.
- 결과는 Pod별 Caffeine 캐시에 최대 10,000건, 7일 동안 보관합니다.
- Open-Meteo 연결은 2초, 응답은 3초까지 기다립니다. 날씨 조회가 실패해도 기록 목록은 표시됩니다.

<br>

### 테스트와 운영 설정

#### test 실행

테스트용 DB를 먼저 생성한 뒤 각 서비스 디렉터리에서 실행합니다.

```powershell
$testCredential = Get-Credential -UserName postgres -Message '테스트 PostgreSQL 접속 계정'
$env:TEST_DB_USERNAME = $testCredential.UserName
$env:TEST_DB_PASSWORD = $testCredential.GetNetworkCredential().Password
.\gradlew.bat test
```

#### prod 실행

각 서비스의 배포 환경에서 다음 변수를 제공합니다. 운영 URL, 사용자명, 비밀번호에는 기본값이 없습니다.

| 변수 | 용도 |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | 해당 서비스 전용 PostgreSQL JDBC URL |
| `DB_USERNAME` | 해당 서비스 DB 계정 |
| `DB_PASSWORD` | 해당 계정 비밀번호, 배포 환경의 Secret으로 주입 |
| `SERVER_PORT` | 선택, 기본 8080 |
| `MEDIA_STORAGE_ROOT` | media-service만 사용, 기본 `/media/images` |
| `MEDIA_BASE_URL` | 선택, flight-record-service만 사용. 사진 삭제를 요청할 media-service 주소, 기본 `http://media-service` |

#### 참고 자료

- [Spring Boot Profiles](https://docs.spring.io/spring-boot/reference/features/profiles.html)
- [Spring Boot Database Initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html)

<br>

### 데이터 모델 (ERD)

Weather는 영속 테이블이 없으므로 아래 ERD에는 Flight Record와 Media의 데이터만 포함합니다.

```mermaid
%%{init: {"theme": "base", "themeVariables": {"primaryColor": "#eff6ff", "primaryTextColor": "#0f172a", "primaryBorderColor": "#3b82f6", "lineColor": "#64748b", "tertiaryColor": "#f8fafc", "fontFamily": "sans-serif"}}}%%
erDiagram
    direction LR

    GUEST ||..o{ FLIGHT_RECORD : "작성 · 1:N"
    FLIGHT_RECORD |o..o{ PHOTO : "첨부 · 기록 연결 선택"
    GUEST ||..o{ PHOTO : "소유 · 1:N"

    GUEST {
        bigint guest_id PK "게스트 식별자"
        varchar nickname UK "표시 이름 · 중복 불가"
        timestamp created_at "생성 시각"
        timestamp updated_at "수정 시각"
    }

    FLIGHT_RECORD {
        bigint flight_record_id PK "탑승 기록 ID"
        bigint guest_id FK "기록 소유자 게스트 ID"
        varchar airline_code "항공사 코드"
        varchar flight_number "편명"
        varchar dep_airport_code "출발 공항 코드"
        varchar arr_airport_code "도착 공항 코드"
        date flight_date "탑승 날짜"
        varchar seat_class "좌석 등급"
        text comment "탑승 후기 · 선택"
        timestamp created_at "작성 시각"
        timestamp updated_at "수정 시각"
    }

    PHOTO {
        bigint photo_id PK "사진 ID"
        bigint flight_record_id "다른 서비스의 기록 ID · NULL 허용"
        bigint guest_id "업로드한 게스트 ID"
        varchar origin_name "업로드 당시 파일명"
        varchar origin_path "EFS 원본 상대 경로"
        varchar thumbnail_path "EFS 썸네일 상대 경로 · 선택"
        varchar content_type "검증한 이미지 MIME 타입"
        bigint file_size "원본 크기 · byte"
        varchar status "현재 저장 값 READY"
        int sort_order "기록 내 사진 표시 순서 · NOT NULL"
        timestamp created_at "등록 시각"
        timestamp updated_at "수정 시각"
    }
```

<br>

### 관계와 서비스 경계

ERD의 연결선은 논리적인 업무 관계입니다. 점선은 부모의 키가 자식의 기본 키에 포함되지 않는 **비식별 관계**이며, 실제 DB 외래 키 사용 여부는 아래 표로 구분합니다.

| 관계 | 의미 | DB 외래 키 |
| --- | --- | --- |
| `Guest → FlightRecord` | 게스트 한 명이 기록을 0개 이상 작성 | 같은 서비스 DB이므로 `flight_record.guest_id → guest.guest_id`에 FK 사용. 컬럼은 NULL 허용 |
| `FlightRecord → Photo` | 기록 하나에 사진 0개 이상, 사진 하나에 기록 0개 또는 1개 | 서비스가 다르므로 `photo.flight_record_id`에 ID만 저장. 연결 전에는 `NULL` |
| `Guest → Photo` | 게스트 한 명이 사진을 0개 이상 업로드 | 서비스가 다르므로 `photo.guest_id`에 게스트 ID만 저장 |

#### 기록 삭제 시 서비스 간 호출

기록과 사진은 서로 다른 DB에 있어 외래 키로 함께 삭제할 수 없습니다. 기록을 삭제하면 `flight-record-service`가 먼저 `media-service`의 내부 API(`DELETE /internal/photos`)로 연결된 사진 삭제를 요청하고, 성공하면 기록을 삭제합니다. 내부 API는 Ingress에 경로가 없어 클러스터 외부에서 호출할 수 없습니다.
