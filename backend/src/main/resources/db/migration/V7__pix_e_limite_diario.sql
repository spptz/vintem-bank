-- Chaves Pix. O UNIQUE é por tipo e valor: uma chave leva a uma conta só. O tipo entra na conta porque
-- os mesmos 11 dígitos podem ser o CPF de uma pessoa e o celular de outra.

CREATE TABLE chave_pix (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    conta_id  BIGINT       NOT NULL,
    tipo      VARCHAR(20)  NOT NULL,
    valor     VARCHAR(254) NOT NULL COMMENT 'CPF e telefone só com dígitos; e-mail e aleatória em minúsculas',
    criada_em DATETIME(6)  NOT NULL,

    CONSTRAINT pk_chave_pix PRIMARY KEY (id),
    CONSTRAINT uk_chave_pix_tipo_valor UNIQUE (tipo, valor),
    CONSTRAINT fk_chave_pix_conta FOREIGN KEY (conta_id) REFERENCES conta (id),
    CONSTRAINT ck_chave_pix_tipo CHECK (tipo IN ('CPF', 'EMAIL', 'TELEFONE', 'ALEATORIA'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- A transação guarda só que foi por Pix, e não a chave: o histórico nunca é apagado, e a chave pode ser
-- um dado pessoal que o dono depois quis excluir.

ALTER TABLE transacao
    ADD COLUMN via_pix BOOLEAN NOT NULL DEFAULT FALSE;

-- Limite diário. Um aumento pedido fica ao lado do limite atual até a hora de valer. Nenhuma tarefa
-- agendada o "ativa": quem lê compara limite_vale_em com a hora de agora.

ALTER TABLE conta
    ADD COLUMN limite_diario     DECIMAL(19,2) NOT NULL DEFAULT 20000.00,
    ADD COLUMN limite_solicitado DECIMAL(19,2) NULL COMMENT 'Aumento pedido, que ainda vai valer ou já vale',
    ADD COLUMN limite_vale_em    DATETIME(6)   NULL COMMENT 'Quando o aumento passa a valer (UTC)',
    ADD CONSTRAINT ck_conta_limite_diario CHECK (limite_diario >= 0),
    ADD CONSTRAINT ck_conta_limite_solicitado CHECK ((limite_solicitado IS NULL) = (limite_vale_em IS NULL));
