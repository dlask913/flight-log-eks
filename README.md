## AWS EKS MSA — 항공 여행 기록

탑승한 항공편의 기록과 사진, 도착지의 과거 날씨를 함께 확인하는 항공 여행 기록 서비스다. Spring Boot 기반의 탑승 기록·사진 관리·날씨 조회 서비스를 분리하고 AWS EKS에서 서비스별 컨테이너 배포를 수행한다.

### 구현 범위

현재 화면은 **닉네임 입력 → 탑승 기록 작성·사진 선택 → 기록 저장 → 반환된 기록 ID로 사진 업로드 → 기록·사진 조회** 순서로 동작한다. 사진 업로드가 실패해도 먼저 저장된 기록은 유지한다.

| 구분 | 현재 구현 | 예정 |
| --- | --- | --- |
| 게스트 | 닉네임으로 생성·조회, 기존 닉네임으로 이어서 사용 | 접근 토큰 인증·기록 소유권 검증 |
| 탑승 기록 | 항공사·편명, 출발·도착 공항, 날짜, 좌석 등급, 후기 등록 및 게스트별 전체 조회 | 기록 수정·삭제, 이용 통계 |
| 사진 | 업로드·목록·원본·썸네일 조회, 동기 썸네일 생성 | 사진 삭제, 먼저 업로드한 사진을 기록에 연결하는 API |
| 날씨 | Open-Meteo 연동, 도착 공항·탑승 날짜별 과거 날씨 조회, 목록에 날씨·최고·최저 기온 표시 | — |
| 항공사·공항 | 프론트엔드 정적 목록 사용 | 카탈로그 API |


### 기술 스택

- Backend: Spring Boot, Spring Data JPA
- 날씨 연동·캐시: Open-Meteo Historical Weather API, Spring RestClient, Caffeine
- Frontend: Vue 3, Quasar Framework
- Database: PostgreSQL
- Container: Docker
- Infrastructure: AWS, Terraform, Kubernetes
- 빌드 자동화: GitHub Actions (이미지 빌드·ECR Push·태그 커밋)
- 배포 자동화: Argo CD (GitOps 기반 Kubernetes 자동 동기화)

### 프로젝트 구조

```text
.
├── .github/
│   └── workflows/             # 이미지 4개 빌드·ECR Push·태그 갱신 워크플로
├── frontend/                  # Vue 3 + Quasar 프론트엔드
├── services/
│   ├── flight-record-service/  # Spring Boot 탑승 기록 서비스
│   ├── media-service/          # Spring Boot 사진 관리 서비스
│   └── weather-service/        # Spring Boot 과거 날씨 조회 서비스 (DB 없음)
├── terraform/                 # AWS 인프라 코드
├── k8s/                       # Deployment, Service, Ingress, PVC 등 배포 설정
├── argocd/                    # Argo CD Helm values와 Application
├── docs/
│   ├── architecture.md        # 인프라 아키텍처
│   ├── api.md                 # 구현된 API와 예정 기능
│   ├── deployment.md          # 인프라 구축 및 배포 절차
│   └── images/                # 인프라 구성도
├── .gitignore
└── README.md
```

### 커밋 컨벤션

[Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/)를 기반으로 `type(scope): 한국어 설명` 형식을 사용한다.

- **type:** `feat` 기능 추가, `fix` 오류 수정, `refactor` 구조 개선, `docs` 문서, `test` 테스트, `build` 의존성·빌드 설정, `ci` 자동화, `chore` 기타 관리
- **scope:** `frontend`, `flight-record`, `media`, `weather`, `terraform`, `k8s`, `repo` (저장소 공통)

```text
feat(flight-record): 탑승 기록 등록 API 구현
fix(media): 사진 삭제 시 소유권 검증 누락 수정
docs: 로컬 실행 방법 추가
ci(frontend): 이미지 빌드 워크플로 추가
```

<br>

### 인프라 구성도

![학습용 AWS EKS 인프라 구성도: 서브넷 6개, 공유 NAT 1개, ALB, EKS의 Frontend·Flight Record·Media·Weather와 Argo CD, RDS Single-AZ, EFS, ECR 저장소 4개, 외부 Open-Meteo API 및 GitHub Actions·Argo CD 기반 GitOps 배포 흐름](docs/images/aws-eks-architecture.png)

#### 주요 설계

- 두 AZ에 Public·App·DB 서브넷을 각각 배치 (총 6개)
- EKS Managed Node Group의 EC2 인스턴스에서 애플리케이션을 실행
- 학습 비용 절감을 위해 NAT Gateway 1개를 공유하고 PostgreSQL RDS는 Single-AZ로 구성
- 네 배포 단위(frontend, flight-record-service, media-service, weather-service)의 이미지를 각각 ECR에 저장한다. 현재 workflow는 네 이미지를 같은 소스 커밋 태그로 빌드하고, 배포 시 함께 적용한다.
- `media-service`의 여러 Pod가 EFS를 공유해 사진 원본과 썸네일을 저장
- RDS 인스턴스는 하나를 사용하되, Flight Record와 Media의 PostgreSQL 데이터베이스와 계정을 분리
- Weather는 DB·EFS 없이 Open-Meteo를 호출하며, 각 Pod의 Caffeine 메모리 캐시에 결과를 보관한다. 외부 호출이 실패해도 기록 목록은 유지한다.

<br>

### 배포 흐름

최초 인프라·컨트롤러·Namespace·DB·PVC 준비와 Argo CD 설치·Application 등록 후에는 다음 흐름으로 배포한다. `main`의 `frontend/` 또는 `services/` 변경 시 빌드가 실행되며, 수동 실행도 지원한다.

```mermaid
flowchart LR
    PUSH["📝 main에 소스 Push"]
    BUILD["⚙️ GitHub Actions<br/>이미지 4개 빌드"]
    ECR["📦 ECR Push"]
    TAG["📋 kustomization.yaml<br/>이미지 태그 갱신·커밋"]
    ARGO["🔄 Argo CD<br/>main의 k8s/ 변경 감지·동기화"]
    EKS["☁️ EKS<br/>Pod 롤링 업데이트"]

    PUSH --> BUILD --> ECR --> TAG --> ARGO --> EKS
```

GitHub Actions는 **이미지 빌드와 태그 갱신까지** 수행한다. 클러스터 안의 Argo CD가 Git의 배포 설정을 읽어 EKS에 반영하므로 Actions에 클러스터 접근 권한이 필요하지 않다. 

실행 명령과 확인 절차는 [이미지 빌드 자동화와 배포](docs/deployment.md#이미지-빌드-자동화와-배포-8단계)를 참고한다.

<br>

### 상세 문서

#### [프론트엔드 화면 및 실행 안내](frontend/README.md)

- 로컬 실행 방법
- 닉네임 입력, 탑승 기록 작성·미리보기, 사진 업로드·조회, 도착지 날씨 표시와 화면 캡처

#### [백엔드 서비스 및 데이터 설계](services/README.md)

- 서비스별 담당 기능과 데이터 저장소
- Weather의 로컬 실행·테스트, 외부 API 연동·캐시·실패 처리
- 실제 Flyway 스키마 기준 게스트·탑승 기록·사진의 ERD와 현재 업로드 흐름
- 서비스 간 논리적 관계와 DB 외래 키 적용 범위

#### [아키텍처 및 설계 이유](docs/architecture.md)

- AWS 인프라 구성 요소
- 서비스별 배포 단위와 DB·EFS 사용 방식
- 3 Tier 서브넷 분리
- 주요 통신 흐름
- 외부 통신 및 라우팅(NAT 용도)
- 학습용 비용·가용성 선택과 제약

#### [API 구성 및 구현 상태](docs/api.md)

- 실제 Ingress 경로, 구현된 엔드포인트와 예정 기능

#### [Kubernetes 리소스 구성](k8s/README.md)

- 요청 흐름·저장소 및 설정 주입·DB 초기화 구성도
- Kustomize 적용 범위와 별도로 준비하는 리소스
- Argo CD 관리 범위와 자동 복구 동작

#### [인프라 구축 및 배포 절차](docs/deployment.md)

- Terraform 작성 순서
- 모듈별 파일 구성
- 검증 및 적용 순서
- Terraform 상태 관리
- Namespace·EFS·DB 초기화, 이미지 빌드·배포·검증 절차
- GitHub Actions 태그 갱신과 Argo CD 자동 배포
- Argo CD 설치·UI 접속·동기화 확인 및 이전 이미지로 복구하는 방법
