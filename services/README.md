
탑승 기록과 사진을 독립적으로 관리하는 Spring Boot 서비스입니다.

| 서비스 | 담당 기능 | 데이터 저장소 |
| --- | --- | --- |
| `flight-record-service` | 기록 소유자 관리, 탑승 기록, 통계 | 전용 PostgreSQL DB |
| `media-service` | 사진 메타데이터, 파일 업로드·조회·삭제, 썸네일 생성 | 전용 PostgreSQL DB + EFS |

<br>

### 데이터 관계 - ERD

**게스트 한 명 → 여러 탑승 기록 → 기록별 여러 사진**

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

<br>

### 컬럼 규칙

| 항목 | 설계 기준 |
| --- | --- |
| 식별자 | `bigint`를 기준으로 한 초안. UUID 등으로 바꾸면 참조 ID 타입도 함께 통일 |
| `guest.nickname` | 필수 표시 이름이며 중복 불가. DB에 `NOT NULL`, `UNIQUE` 제약을 적용하고, 소유권 확인이나 인증 수단으로는 사용하지 않음 |
| `flight_record.flight_date` | 사용자가 입력하는 탑승 날짜. 출발·도착 시각이 필요해지면 별도 컬럼 추가 |
| `photo.flight_record_id` | `NULL` 허용. 기록 생성 전 업로드 시 비워 두고, 기록 생성 후 해당 ID로 연결 |
| `photo.owner_id` | 업로드 시점부터 필수. 인증된 게스트 ID를 사용하며, 연결할 기록의 소유자와 같아야 함 |
| `photo.thumbnail_path` | 썸네일 생성 전이나 실패 시 `NULL` 허용 |
| `photo.status` | 원본 저장 후 `PROCESSING`, 썸네일 생성 완료 시 `READY`, 처리 실패 시 `FAILED`. 기록 연결 여부는 이 값이 아닌 `flight_record_id`로 구분 |
| `photo.sort_order` | 기록 연결 시 화면에서 선택한 사진 순서로 지정. 미연결 상태에서는 기본값 0, 같은 값이면 `id`로 추가 정렬 |
| `created_at`, `updated_at` | PostgreSQL `timestamptz` 사용. 화면에서는 사용자 시간대로 표시 |
