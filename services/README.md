## Backend

> 탑승 기록과 사진을 독립적으로 관리하는 Spring Boot 기반 MSA 백엔드입니다.

<br>

### 서비스 구성

| 서비스 | 담당 기능 | 데이터 저장소 |
| --- | --- | --- |
| `flight-record-service` | 기록 소유자 관리, 탑승 기록, 통계 | 전용 PostgreSQL DB |
| `media-service` | 사진 메타데이터, 파일 업로드·조회·삭제, 썸네일 생성 | 전용 PostgreSQL DB + EFS |

<br>

### DB 구성

두 서비스는 같은 PostgreSQL 서버를 사용하더라도 DB를 분리합니다. 테스트 역시 로컬 PostgreSQL의 별도 DB를 사용합니다.

#### 프로필 구성

| 프로필 | flight-record-service DB | media-service DB | HTTP 포트 | 활성화 |
| --- | --- | --- | --- | --- |
| `local` | `flight_record_db` | `media_db` | 8081 / 8082 | 프로필을 지정하지 않으면 기본 적용 |
| `prod` | 서비스별 `DB_URL`로 지정 | 서비스별 `DB_URL`로 지정 | 둘 다 기본 8080 | `SPRING_PROFILES_ACTIVE=prod` |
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


#### 로컬 DB 생성

PostgreSQL 서버가 `localhost:5432`에서 실행 중이어야 합니다. 비밀번호는 PostgreSQL 설치 시 설정한 계정 비밀번호를 사용합니다.

```powershell
& 'C:\Program Files\PostgreSQL\17\bin\psql.exe' `
  -h localhost -p 5432 -U postgres -d postgres -W `
  -f .\scripts\create-local-databases.sql
```

#### local 실행


```powershell
$env:SPRING_PROFILES_ACTIVE = 'local'
$dbCredential = Get-Credential -UserName postgres -Message '로컬 PostgreSQL 접속 계정'
$env:DB_USERNAME = $dbCredential.UserName
$env:DB_PASSWORD = $dbCredential.GetNetworkCredential().Password
.\gradlew.bat bootRun
```

기본 접속 URL:

```text
flight-record-service: jdbc:postgresql://localhost:5432/flight_record_db
media-service:         jdbc:postgresql://localhost:5432/media_db
```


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

#### 참고 자료

- [Spring Boot Profiles](https://docs.spring.io/spring-boot/reference/features/profiles.html)
- [Spring Boot Database Initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html)

<br>

### 데이터 모델 (ERD)

**게스트는 탑승 기록과 사진을 각각 소유하며, 사진은 기록에 연결하기 전에도 존재할 수 있습니다.**

기록 작성 중 사진을 먼저 업로드하거나, 이미 생성된 기록에 사진을 추가할 수 있습니다. 사진은 업로드한 게스트에게 반드시 속하며, 기록에 연결되기 전에는 독립적으로 보관합니다. 사진 하나가 속하는 기록은 0개 또는 1개이고, 기록 하나에는 사진을 0개 이상 첨부할 수 있습니다.

```mermaid
%%{init: {"theme": "base", "themeVariables": {"primaryColor": "#eff6ff", "primaryTextColor": "#0f172a", "primaryBorderColor": "#3b82f6", "lineColor": "#64748b", "tertiaryColor": "#f8fafc", "fontFamily": "sans-serif"}}}%%
erDiagram
    direction LR

    GUEST ||..o{ FLIGHT_RECORD : "작성 · 1:N"
    FLIGHT_RECORD |o..o{ PHOTO : "첨부 · 기록 연결 선택"
    GUEST ||..o{ PHOTO : "소유 · 1:N"

    GUEST {
        bigint id PK "게스트 식별자"
        varchar nickname UK "표시 이름 · 중복 불가"
        timestamptz created_at "생성 시각"
        timestamptz updated_at "수정 시각"
    }

    FLIGHT_RECORD {
        bigint id PK "탑승 기록 ID"
        bigint guest_id FK "기록 소유자 게스트 ID"
        varchar airline_code "항공사 코드"
        varchar flight_number "편명"
        varchar departure_airport_code "출발 공항 코드"
        varchar arrival_airport_code "도착 공항 코드"
        date flight_date "탑승 날짜"
        varchar seat_class "좌석 등급"
        text memo "탑승 후기 · 선택"
        timestamptz created_at "작성 시각"
        timestamptz updated_at "수정 시각"
    }

    PHOTO {
        bigint id PK "사진 ID"
        bigint flight_record_id "다른 서비스의 기록 ID · NULL 허용"
        bigint owner_id "업로드한 게스트 ID"
        varchar original_filename "업로드 당시 파일명"
        varchar original_path "EFS 원본 상대 경로"
        varchar thumbnail_path "EFS 썸네일 상대 경로 · 선택"
        varchar content_type "검증한 이미지 MIME 타입"
        bigint file_size "원본 크기 · byte"
        varchar status "PROCESSING / READY / FAILED"
        int sort_order "기록 내 사진 표시 순서"
        timestamptz created_at "등록 시각"
        timestamptz updated_at "수정 시각"
    }
```

<br>

### 관계와 서비스 경계

ERD의 연결선은 논리적인 업무 관계입니다. 점선은 부모의 키가 자식의 기본 키에 포함되지 않는 **비식별 관계**이며, 실제 DB 외래 키 사용 여부는 아래 표로 구분합니다.

| 관계 | 의미 | DB 외래 키 |
| --- | --- | --- |
| `Guest → FlightRecord` | 게스트 한 명이 기록을 0개 이상 작성 | 같은 서비스 DB이므로 `flight_record.guest_id → guest.id`에 FK 사용 |
| `FlightRecord → Photo` | 기록 하나에 사진 0개 이상, 사진 하나에 기록 0개 또는 1개 | 서비스가 다르므로 `photo.flight_record_id`에 ID만 저장. 연결 전에는 `NULL` |
| `Guest → Photo` | 게스트 한 명이 사진을 0개 이상 업로드 | 서비스가 다르므로 `photo.owner_id`에 게스트 ID만 저장 |
