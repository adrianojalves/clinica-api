CREATE TABLE table_texto_recibo (
    id BIGINT NOT NULL DEFAULT 0,
    texto TEXT NOT NULL,
    PRIMARY KEY (id)
);

INSERT INTO table_texto_recibo (id, texto) VALUES (0, '');
