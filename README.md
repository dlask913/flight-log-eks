## AWS EKS MSA — 항공 여행 기록

탑승한 항공편의 기록과 사진을 남기는 항공 여행 기록 서비스를 구현하여 Spring Boot 기반의 탑승 기록, 사진 관리 서비스를 분리하고 AWS EKS에서 서비스별 컨테이너 배포를 수행한다.


### 구현 범위

- 닉네임 입력 → 탑승 기록 작성·사진 업로드(선택) → 기록 저장·사진 연결 → 내 기록 및 사진 조회 순서로 사용한다. 기록 저장 전에 사진을 업로드하거나, 저장한 기록에 사진을 추가할 수 있다.
- 항공사·공항 목록은 초기 데이터로 제공하고, 탑승 내용은 사용자가 직접 입력한다.

```
1. 탑승 기록: 항공사·편명, 출발·도착 공항, 탑승 날짜, 좌석 등급, 짧은 후기 등록·수정·삭제
2. 사진 관리: 사진 업로드·조회·삭제 및 썸네일 생성
3. 간단한 통계: 연도별 탑승 횟수와 항공사·공항별 이용 횟수
4. 게스트 사용: 닉네임은 표시 이름으로 사용하며, 기록 소유자는 별도 게스트 식별자와 접근 토큰으로 구분
```

### 서비스 구성

| 배포 단위 | 역할 |
| --- | --- |
| `frontend` | Vue 3 + Quasar 기반 기록 작성·조회, 사진 첨부, 통계 화면 |
| `flight-record-service` | 탑승 기록과 소유권 관리, 간단한 통계 |
| `media-service` | 사진 파일과 메타데이터 관리, 썸네일 생성 |

### 기술 스택

- Backend: Spring Boot, Spring Data JPA
- Frontend: Vue 3, Quasar Framework
- Database: PostgreSQL
- Container: Docker
- Infrastructure: AWS, Terraform, Kubernetes
- CI/CD: GitHub Actions (구축 예정)

### 프로젝트 구조

```text
.
├── .github/
│   └── workflows/           # 서비스별 CI/CD 워크플로 (작성 예정)
├── frontend/                # Vue 3 + Quasar 프론트엔드
├── services/
│   ├── flight-record-service/  # Spring Boot 탑승 기록 서비스
│   └── media-service/       # Spring Boot 사진 관리 서비스
├── terraform/               # AWS 인프라 코드
├── k8s/                     # Deployment, Service, Ingress, PVC 등 배포 설정
├── docs/
│   ├── architecture.md      # 인프라 아키텍처
│   ├── api.md               # API 설계 초안
│   ├── deployment.md        # 구축 및 배포 계획
│   └── images/              # 인프라 구성도
├── .gitignore
└── README.md
```


<br>


## 인프라 구성도

![학습용 AWS EKS 인프라 구성도: 2개 AZ, 퍼블릭 서브넷 2개, App 프라이빗 서브넷 2개, DB 프라이빗 서브넷 2개, ALB, 공유 NAT Gateway 1개, EKS, RDS Single-AZ, EFS, ECR](docs/images/aws-eks-architecture.png)

### 주요 설계

- 두 AZ에 Public·App·DB 서브넷을 각각 배치 (총 6개)
- EKS Managed Node Group에서 EC2 로 애플리케이션을 실행
- 학습 비용 절감을 위해 NAT Gateway 1개를 공유하고 PostgreSQL RDS는 Single-AZ로 구성
- 세 배포 단위의 이미지를 각각 ECR에 저장하고 독립적으로 배포
- `media-service`의 여러 Pod가 EFS를 공유해 사진 원본과 썸네일을 저장
- RDS 인스턴스는 하나를 사용하되, 백엔드 서비스별 PostgreSQL 데이터베이스와 계정을 분리

<br>

## 상세 문서

### [프론트엔드 화면 및 실행 안내](frontend/README.md)

- 로컬 실행 방법
- 닉네임 입력, 탑승 기록 작성·미리보기, 저장 완료, 전체 목록 화면 설명과 캡처
- 주요 화면·컴포넌트·상태 관리 코드의 역할

### [백엔드 서비스 및 데이터 설계](services/README.md)

- 서비스별 담당 기능과 데이터 저장소
- 게스트·탑승 기록·사진의 ERD와 서비스 간 관계
- 기록 생성 전 사진 업로드를 고려한 데이터 관계와 컬럼 규칙

### [아키텍처 및 설계 이유](docs/architecture.md)

- AWS 인프라 구성 요소
- 서비스별 배포 단위와 DB·EFS 사용 방식
- 3 Tier 서브넷 분리
- 주요 통신 흐름
- 외부 통신 및 라우팅(NAT 용도)
- 학습용 비용·가용성 선택과 제약

### [API 설계 초안](docs/api.md)

- 기본 경로별 대상 서비스와 제공 기능

### [인프라 구축 계획](docs/deployment.md)

- Terraform 작성 순서
- 첫 구현 범위와 파일 구성
- 검증 및 적용 순서
- Terraform 상태 관리
- 서비스별 이미지 배포 계획과 기능 검증 항목

### 커밋 컨벤션

[Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/)를 기반 `type(scope): 한국어 설명` 형식 사용

- **type:** `feat` 기능 추가, `fix` 오류 수정, `refactor` 구조 개선, `docs` 문서, `test` 테스트, `build` 의존성·빌드 설정, `ci` 자동화, `chore` 기타 관리
- **scope:** `frontend`, `flight-record`, `media`, `terraform`, `k8s`, `repo` (저장소 공통)

```text
feat(flight-record): 탑승 기록 등록 API 구현
fix(media): 사진 삭제 시 소유권 검증 누락 수정
docs: 로컬 실행 방법 추가
ci(frontend): 이미지 빌드 워크플로 추가
```
