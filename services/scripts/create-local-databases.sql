-- psql 전용 스크립트입니다. CREATE DATABASE 권한이 있는 계정으로 postgres DB에서 실행하세요.
-- 이미 존재하는 DB는 유지하며, 테이블과 데이터는 삭제하지 않습니다.
\set ON_ERROR_STOP on

SELECT format('CREATE DATABASE %I', database_name)
FROM (VALUES
    ('flight_record_db'),
    ('media_db'),
    ('flight_record_test_db'),
    ('media_test_db')
) AS databases(database_name)
WHERE NOT EXISTS (
    SELECT 1 FROM pg_database WHERE datname = database_name
)
\gexec
