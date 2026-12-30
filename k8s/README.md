## Kubernetes 리소스 구성

현재 `k8s/`에 선언된 리소스 기준 구성입니다. 배포 명령과 적용 순서는 [배포 문서](../docs/deployment.md)를 참고합니다.

### 구성도

실선은 요청·데이터 흐름, 점선은 설정·리소스 참조 관계입니다.

#### 요청 흐름과 저장소

```mermaid
flowchart TB
    USER["🧑‍💻 사용자 브라우저"]
    ALB["🌐 AWS ALB<br/>HTTP :80 · 허용된 공인 IP만 접근"]
    subgraph EKS["☁️ Amazon EKS"]
        subgraph NS["📁 Namespace: flight-record"]
            ING["📋 Ingress: flight-record<br/>ingressClassName: alb"]
            FS["🔀 Service: frontend<br/>ClusterIP :80 → :8080"]
            BS["🔀 Service: flight-record-service<br/>ClusterIP :80 → :8080"]
            MS["🔀 Service: media-service<br/>ClusterIP :80 → :8080"]
            WS["🔀 Service: weather-service<br/>ClusterIP :80 → :8080"]
            FP["📦 Deployment: frontend<br/>Nginx · Vue SPA<br/>Pod × 2"]
            BP["📦 Deployment: flight-record-service<br/>Spring Boot<br/>Pod × 2"]
            MP["📦 Deployment: media-service<br/>Spring Boot<br/>Pod × 2"]
            WP["📦 Deployment: weather-service<br/>Spring Boot · Caffeine<br/>Pod × 2 · DB 없음"]
            PVC["💾 PVC: media-efs<br/>ReadWriteMany<br/>/media/images에 마운트"]
        end
        SC["🗂️ StorageClass: efs-sc<br/>EFS CSI 동적 프로비저닝"]
        PV["💽 PV<br/>CSI가 동적 생성"]
    end
    subgraph RDS["🗄️ RDS PostgreSQL · Single-AZ"]
        FDB[("🗄️ flight_record_db<br/>flight_record_app")]
        MDB[("🗄️ media_db<br/>media_app")]
    end
    EFS[("🖼️ Amazon EFS<br/>Access Point · 공유 사진 파일")]
    NAT["🌐 공유 NAT Gateway → IGW"]
    WEATHER["🌤️ Open-Meteo<br/>Historical Weather API"]
    USER --> ALB
    ING -. "Load Balancer Controller가 반영" .-> ALB
    ING -. "/ 대상" .-> FS
    ING -. "/api/flight-records · /api/guest 대상" .-> BS
    ING -. "/api/photo 대상" .-> MS
    ING -. "/api/weather 대상" .-> WS
    FS -. "Pod 선택" .-> FP
    BS -. "Pod 선택" .-> BP
    MS -. "Pod 선택" .-> MP
    WS -. "Pod 선택" .-> WP
    ALB -->|"/"| FP
    ALB -->|"/api/flight-records · /api/guest"| BP
    ALB -->|"/api/photo"| MP
    ALB -->|"/api/weather"| WP
    WP -->|"캐시 미적중 시 HTTPS"| NAT
    NAT --> WEATHER
    BP -->|"PostgreSQL :5432"| FDB
    MP -->|"PostgreSQL :5432"| MDB
    BP -->|"기록 삭제 시 사진 삭제 요청<br/>/internal/photos"| MS
    MP --- PVC
    PVC -. "storageClassName" .-> SC
    PVC -. "바인딩" .-> PV
    PV --- EFS
    classDef app fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e
    classDef storage fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef routing fill:#fff7ed,stroke:#ea580c,color:#7c2d12
    class FP,BP,MP,WP app
    class PVC,PV,SC,EFS,FDB,MDB storage
    class ALB,ING,FS,BS,MS,WS,NAT routing
```

#### 설정 주입과 DB 초기화

```mermaid
flowchart LR
    subgraph NS["📁 Namespace: flight-record"]
        CONFIG["⚙️ ConfigMap: backend-config<br/>prod 프로필 · 헬스 프로브 활성화"]
        FSECRET["🔐 Secret: flight-record-service-db<br/>DB_URL · DB_USERNAME · DB_PASSWORD"]
        MSECRET["🔐 Secret: media-service-db<br/>DB_URL · DB_USERNAME · DB_PASSWORD"]
        FLIGHT["📦 flight-record-service<br/>Pod × 2"]
        MEDIA["📦 media-service<br/>Pod × 2"]
        WEATHER["📦 weather-service<br/>Pod × 2 · DB Secret 없음"]
        MASTER["🔑 임시 Secret: rds-master"]
        SQL["⚙️ ConfigMap: db-init-sql<br/>init-databases.sql"]
        JOB["🛠️ 일회성 Job: db-init<br/>psql Pod"]
        CONFIG -. "환경변수" .-> FLIGHT
        CONFIG -. "환경변수" .-> MEDIA
        CONFIG -. "환경변수" .-> WEATHER
        FSECRET -. "환경변수" .-> FLIGHT
        MSECRET -. "환경변수" .-> MEDIA
        MASTER -. "마스터 접속 정보" .-> JOB
        SQL -. "/sql에 마운트" .-> JOB
        FSECRET -. "생성할 계정 비밀번호" .-> JOB
        MSECRET -. "생성할 계정 비밀번호" .-> JOB
    end
    RDS[("🗄️ RDS PostgreSQL<br/>서비스별 DB·계정")]
    JOB -->|"DB·계정 생성 및 권한 설정"| RDS
```

### 적용 범위

| 구분 | 리소스 |
| --- | --- |
| Argo CD 자동 동기화 (`k8s/kustomization.yaml`) | `backend-config`, Deployment 4개, Service 4개, Ingress |
| 별도 YAML 적용 | Namespace, StorageClass, Media PVC, DB 초기화 Job |
| 배포 문서의 명령으로 생성 | 서비스별 DB Secret, 임시 `rds-master` Secret, `db-init-sql` ConfigMap |
| 동적 생성 | EFS PV·Access Point, ALB 및 관련 AWS 리소스 |
| 검증 전용 | `tests/efs/`의 별도 Namespace·StorageClass·PVC·Deployment |

DB 초기화 Job과 임시 마스터 Secret은 초기화 완료 후 정리하며 서비스 DB Secret은 애플리케이션에 사용합니다. EFS 테스트 절차는 [검증 문서](tests/efs/README.md)를 참고합니다.
