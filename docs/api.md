## API 구성 및 구현 상태

현재 Controller와 Ingress에 구현된 경로를 정리합니다. 

### 경로와 대상 서비스

| 기본 경로 | 대상 서비스 | 현재 제공 기능 |
| --- | --- | --- |
| `/` | `frontend` | Vue 3 + Quasar 화면 제공, history 모드의 `/records/new` 포함 |
| `/api/guest` | `flight-record-service` | 게스트 생성·닉네임 조회 |
| `/api/flight-records` | `flight-record-service` | 탑승 기록 생성·게스트별 전체 목록 조회·삭제 |
| `/api/photo` | `media-service` | 사진 업로드·목록·원본·썸네일 조회 |
| `/api/weather` | `weather-service` | 공항·날짜별 과거 일별 날씨 일괄 조회 |

### 구현된 엔드포인트

| 메서드 | 경로 | 내용 |
| --- | --- | --- |
| POST | `/api/guest` | JSON의 `nickname`으로 게스트 생성 |
| GET | `/api/guest?nickname=...` | 기존 닉네임으로 게스트 조회 |
| POST | `/api/flight-records` | JSON의 `guestId`와 탑승 정보로 기록 생성 |
| GET | `/api/flight-records/{guestId}` | 게스트의 전체 기록 조회, 탑승 날짜·기록 ID 내림차순 |
| DELETE | `/api/flight-records/{flightRecordId}?guestId=...` | 기록과 연결된 사진 삭제, 성공 시 204 |
| POST | `/api/photo` | `multipart/form-data`의 `photoMetadata`와 `imageFiles`로 사진 1~3장 업로드 |
| GET | `/api/photo?guestId=...` | 게스트 사진 목록 조회, 기록 ID·표시 순서 오름차순 |
| GET | `/api/photo/{photoId}/file` | 원본 이미지 조회 |
| GET | `/api/photo/{photoId}/thumbnail` | 썸네일 조회, 없으면 404 |
| POST | `/api/weather/daily/search` | 공항 코드·날짜 목록으로 일별 최고·최저 기온과 날씨 조회 (1~50건) |


### 예정 기능

- 탑승 기록 수정, 사진 개별 삭제 및 기존 사진의 기록 연결
- `/api/stats`: 연도별 탑승 횟수와 항공사·공항별 이용 통계
- `/api/catalog`: 항공사·공항 목록. 현재는 프론트엔드 정적 데이터를 사용
- 접근 토큰 인증·게스트 및 기록 소유권 검증
- 서비스 간 사진 확인용 내부 API, 내부 API 호출 권한 검증
