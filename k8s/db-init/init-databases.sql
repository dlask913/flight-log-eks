-- RDS 마스터 계정으로 postgres DB에 접속해 실행합니다. (db-init-job.yaml에서 실행)
-- 다시 실행해도 안전합니다: 없으면 만들고, 비밀번호는 항상 Kubernetes Secret 값으로 맞춥니다.
\set ON_ERROR_STOP on
\getenv flight_record_password FLIGHT_RECORD_DB_PASSWORD
\getenv media_password MEDIA_DB_PASSWORD

-- 1) 서비스 계정
SELECT format('CREATE ROLE %I LOGIN', r)
FROM (VALUES ('flight_record_app'), ('media_app')) AS t(r)
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = r)
\gexec

ALTER ROLE flight_record_app PASSWORD :'flight_record_password';
ALTER ROLE media_app PASSWORD :'media_password';

-- 2) 다른 역할을 DB 소유자로 지정하려면 그 역할로 SET ROLE 할 수 있어야 합니다.
--    CREATEROLE 계정(RDS 마스터)은 만든 역할에 ADMIN OPTION만 자동으로 받으므로 직접 멤버십을 부여합니다.
GRANT flight_record_app, media_app TO CURRENT_USER;

-- 3) 서비스 DB (소유자 = 서비스 계정 → Flyway가 public 스키마에 테이블 생성 가능)
SELECT format('CREATE DATABASE %I OWNER %I', db, owner)
FROM (VALUES ('flight_record_db', 'flight_record_app'),
             ('media_db',         'media_app')) AS t(db, owner)
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = db)
\gexec

-- 4) 다른 서비스의 DB에는 접속하지 못하게 (소유자는 계속 접속 가능)
REVOKE CONNECT ON DATABASE flight_record_db FROM PUBLIC;
REVOKE CONNECT ON DATABASE media_db FROM PUBLIC;
