-- A categoria que quem enviou deu a uma transferência (Alimentação, Lazer...).
--
-- Fica numa tabela à parte, e não em transacao, por dois motivos: a pessoa pode trocar a categoria quando
-- quiser, e transacao nunca é alterada; e ela é uma anotação só de quem enviou, que quem recebeu não vê.
--
-- Uma linha por transferência. Sem linha, a transferência conta como OUTROS.

CREATE TABLE categoria_transferencia (
    transacao_id BIGINT      NOT NULL,
    categoria    VARCHAR(20) NOT NULL,

    CONSTRAINT pk_categoria_transferencia PRIMARY KEY (transacao_id),
    CONSTRAINT fk_categoria_transferencia_transacao FOREIGN KEY (transacao_id) REFERENCES transacao (id),
    CONSTRAINT ck_categoria_transferencia CHECK (categoria IN (
        'ALIMENTACAO', 'MORADIA', 'TRANSPORTE', 'LAZER', 'SAUDE', 'EDUCACAO', 'COMPRAS', 'OUTROS'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
