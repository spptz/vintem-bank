-- Contatos: contas para as quais a pessoa transfere com frequência.
--
-- Guardamos a conta, e não a chave Pix usada para achá-la. Uma chave pode ser excluída e cadastrada por outra
-- pessoa, e o contato passaria a apontar para um estranho; a conta nunca troca de dono. Assim também não
-- guardamos o CPF, o e-mail ou o telefone de terceiros.

CREATE TABLE contato (
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    conta_id         BIGINT      NOT NULL COMMENT 'De quem é a lista',
    conta_contato_id BIGINT      NOT NULL COMMENT 'Quem foi salvo',
    apelido          VARCHAR(40) NULL,
    criado_em        DATETIME(6) NOT NULL,

    CONSTRAINT pk_contato PRIMARY KEY (id),
    CONSTRAINT uk_contato UNIQUE (conta_id, conta_contato_id),
    CONSTRAINT fk_contato_conta FOREIGN KEY (conta_id) REFERENCES conta (id),
    CONSTRAINT fk_contato_conta_contato FOREIGN KEY (conta_contato_id) REFERENCES conta (id),
    CONSTRAINT ck_contato_outra_pessoa CHECK (conta_id <> conta_contato_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
