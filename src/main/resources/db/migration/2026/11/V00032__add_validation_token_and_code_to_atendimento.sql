ALTER TABLE table_atendimento
    ADD COLUMN validation_token VARCHAR(36) NULL AFTER codigo_guia,
    ADD COLUMN validation_code VARCHAR(20) NULL AFTER validation_token,
    ADD CONSTRAINT uk_atendimento_validation_token UNIQUE (validation_token),
    ADD CONSTRAINT uk_atendimento_validation_code UNIQUE (validation_code);
