## AWS EKS MSA — 항공 여행 기록

탑승한 항공편의 기록과 사진을 남기는 항공 여행 기록 서비스를 구현하여 Spring Boot 기반의 탑승 기록, 사진 관리 서비스를 분리하고 AWS EKS에서 서비스별 컨테이너 배포를 수행한다.

### 구현 범위

현재 화면은 **닉네임 입력 → 탑승 기록 작성·사진 선택 → 기록 저장 → 반환된 기록 ID로 사진 업로드 → 기록·사진 조회** 순서로 동작한다. 사진 업로드가 실패해도 먼저 저장된 기록은 유지한다.

| 구분 | 현재 구현 | 예정 |
| --- | --- | --- |
| 게스트 | 닉네임으로 생성·조회, 기존 닉네임으로 이어서 사용 | 접근 토큰 인증·기록 소유권 검증 |
| 탑승 기록 | 항공사·편명, 출발·도착 공항, 날짜, 좌석 등급, 후기 등록 및 게스트별 전체 조회 | 기록 수정·삭제, 이용 통계 |
| 사진 | 업로드·목록·원본·썸네일 조회, 동기 썸네일 생성 | 사진 삭제, 먼저 업로드한 사진을 기록에 연결하는 API |
| 항공사·공항 | 프론트엔드 정적 목록 사용 | 카탈로그 API |


### 기술 스택

- Backend: Spring Boot, Spring Data JPA
- Frontend: Vue 3, Quasar Framework
- Database: PostgreSQL
- Container: Docker
- Infrastructure: AWS, Terraform, Kubernetes
- 빌드 자동화: GitHub Actions (이미지 빌드·ECR Push·태그 커밋)
- 배포: 로컬에서 Kubernetes에 수동 적용

### 프로젝트 구조

```text
.
├── .github/
│   └── workflows/             # 이미지 3개 빌드·ECR Push·태그 갱신 워크플로
├── frontend/                  # Vue 3 + Quasar 프론트엔드
├── services/
│   ├── flight-record-service/  # Spring Boot 탑승 기록 서비스
│   └── media-service/          # Spring Boot 사진 관리 서비스
├── terraform/                 # AWS 인프라 코드
├── k8s/                       # Deployment, Service, Ingress, PVC 등 배포 설정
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
- **scope:** `frontend`, `flight-record`, `media`, `terraform`, `k8s`, `repo` (저장소 공통)

```text
feat(flight-record): 탑승 기록 등록 API 구현
fix(media): 사진 삭제 시 소유권 검증 누락 수정
docs: 로컬 실행 방법 추가
ci(frontend): 이미지 빌드 워크플로 추가
```

<br>

### 인프라 구성도

![학습용 AWS EKS 인프라 구성도: 2개 AZ, 퍼블릭 서브넷 2개, App 프라이빗 서브넷 2개, DB 프라이빗 서브넷 2개, ALB, 공유 NAT Gateway 1개, EKS, RDS Single-AZ, EFS, ECR](docs/images/aws-eks-architecture.png)

#### 주요 설계

- 두 AZ에 Public·App·DB 서브넷을 각각 배치 (총 6개)
- EKS Managed Node Group의 EC2 인스턴스에서 애플리케이션을 실행
- 학습 비용 절감을 위해 NAT Gateway 1개를 공유하고 PostgreSQL RDS는 Single-AZ로 구성
- 세 배포 단위의 이미지를 각각 ECR에 저장한다. 현재 workflow는 세 이미지를 같은 소스 커밋 태그로 빌드하고, 배포 시 함께 적용한다.
- `media-service`의 여러 Pod가 EFS를 공유해 사진 원본과 썸네일을 저장
- RDS 인스턴스는 하나를 사용하되, 백엔드 서비스별 PostgreSQL 데이터베이스와 계정을 분리

<br>

### 배포 흐름

최초 인프라·컨트롤러·Namespace·DB·PVC 준비 후에는 다음 흐름으로 배포한다. `main`의 `frontend/` 또는 `services/` 변경 시 빌드가 실행되며, 수동 실행도 지원한다.

```mermaid
flowchart LR
    PUSH["📝 main에 소스 Push"]
    BUILD["⚙️ GitHub Actions<br/>이미지 3개 빌드"]
    ECR["📦 ECR Push"]
    TAG["📋 kustomization.yaml<br/>이미지 태그 갱신·커밋"]
    LOCAL["💻 로컬<br/>git pull → kubectl apply"]
    EKS["☁️ EKS<br/>Pod 롤링 업데이트"]

    PUSH --> BUILD --> ECR --> TAG --> LOCAL --> EKS
```

GitHub Actions는 **이미지 빌드와 태그 갱신까지** 수행하며, EKS 배포는 접근이 허용된 로컬 환경에서 수동으로 실행한다. 

실행 명령과 확인 절차는 [이미지 빌드 자동화와 배포](docs/deployment.md#이미지-빌드-자동화와-배포-8단계)를 참고한다.

<br>

### 상세 문서

#### [프론트엔드 화면 및 실행 안내](frontend/README.md)

- 로컬 실행 방법
- 닉네임 입력, 탑승 기록 작성·미리보기, 저장 완료, 전체 목록 화면 설명과 캡처

#### [백엔드 서비스 및 데이터 설계](services/README.md)

- 서비스별 담당 기능과 데이터 저장소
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

#### [인프라 구축 및 배포 절차](docs/deployment.md)

- Terraform 작성 순서
- 모듈별 파일 구성
- 검증 및 적용 순서
- Terraform 상태 관리
- Namespace·EFS·DB 초기화, 이미지 빌드·배포·검증 절차
- GitHub Actions 태그 갱신과 로컬 수동 배포
