-- Инициализация дополнительной базы данных для сервиса rule-management-service
-- Основная БД kaspi_ledger создается автоматически через переменную POSTGRES_DB
CREATE DATABASE kaspi_rules;
GRANT ALL PRIVILEGES ON DATABASE kaspi_rules TO kaspi;
