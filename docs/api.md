## API 설계 초안

항공 여행 기록·사진 관리 서비스의 API 경로와 대상 서비스를 정리합니다. 

### 경로와 대상 서비스

아래는 Ingress 라우팅에 사용할 기본 경로입니다. 개별 API의 전체 엔드포인트 목록은 구현 전에 구체화합니다.

| 기본 경로 | 대상 서비스 | 주요 기능 |
| --- | --- | --- |
| `/` | `frontend` | Vue 3 + Quasar 화면 제공 (API 경로가 아닌 웹 화면 경로) |
| `/api/flight-records` | `flight-record-service` | 탑승 기록 등록·수정·조회·삭제 |
| `/api/stats` | `flight-record-service` | 연도별 탑승 횟수, 항공사·공항별 이용 통계 |
| `/api/catalog` | `flight-record-service` | 항공사·공항 목록 |
| `/api/guests` | `flight-record-service` | 닉네임을 입력해 게스트 사용 시작 |
| `/api/media` | `media-service` | 사진 업로드·기록 연결·조회·삭제 및 썸네일 조회 |

각 백엔드는 해당 경로를 처리하도록 구현합니다. 서비스 간 사진 확인·정리용 내부 API는 공개 Ingress에 연결하지 않고 Kubernetes Service로 호출합니다. 내부 API의 경로와 호출 권한은 별도로 정의할 예정입니다.