-- Vintém Bank: estrutura inicial.
-- Regras importantes também ficam no banco (CHECK, UNIQUE, FK), como última linha de defesa:
-- mesmo que o código tenha um bug, o banco recusa um saldo negativo ou um valor zerado.
-- Datas são gravadas em UTC.

CREATE TABLE usuario (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(120) NOT NULL,
    cpf        CHAR(11)     NOT NULL COMMENT 'Somente os 11 dígitos, sem pontuação',
    email      VARCHAR(254) NOT NULL,
    senha_hash VARCHAR(100) NOT NULL COMMENT 'Hash BCrypt, nunca a senha',
    criado_em  DATETIME(6)  NOT NULL,

    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT uk_usuario_cpf UNIQUE (cpf),
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT ck_usuario_cpf_digitos CHECK (cpf REGEXP '^[0-9]{11}$')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;


CREATE TABLE conta (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT        NOT NULL,
    numero     VARCHAR(20)   NOT NULL,
    saldo      DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    status     VARCHAR(20)   NOT NULL DEFAULT 'ATIVA',

    CONSTRAINT pk_conta PRIMARY KEY (id),
    CONSTRAINT uk_conta_numero UNIQUE (numero),
    CONSTRAINT uk_conta_usuario UNIQUE (usuario_id),
    CONSTRAINT fk_conta_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_conta_saldo_nao_negativo CHECK (saldo >= 0),
    CONSTRAINT ck_conta_status CHECK (status IN ('ATIVA', 'BLOQUEADA', 'ENCERRADA'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;


CREATE TABLE transacao (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    tipo               VARCHAR(20)   NOT NULL,
    valor              DECIMAL(19,2) NOT NULL,
    conta_origem_id    BIGINT        NULL COMMENT 'Nula em depósito',
    conta_destino_id   BIGINT        NOT NULL,
    data_hora          DATETIME(6)   NOT NULL,
    chave_idempotencia VARCHAR(64)   NOT NULL,

    CONSTRAINT pk_transacao PRIMARY KEY (id),
    CONSTRAINT uk_transacao_chave_idempotencia UNIQUE (chave_idempotencia),
    CONSTRAINT fk_transacao_conta_origem FOREIGN KEY (conta_origem_id) REFERENCES conta (id),
    CONSTRAINT fk_transacao_conta_destino FOREIGN KEY (conta_destino_id) REFERENCES conta (id),
    CONSTRAINT ck_transacao_valor_positivo CHECK (valor > 0),
    CONSTRAINT ck_transacao_tipo CHECK (tipo IN ('DEPOSITO', 'TRANSFERENCIA')),
    -- Depósito não tem origem. Transferência tem origem, e ela é diferente do destino.
    CONSTRAINT ck_transacao_origem CHECK (
        (tipo = 'DEPOSITO' AND conta_origem_id IS NULL)
        OR (tipo = 'TRANSFERENCIA' AND conta_origem_id IS NOT NULL AND conta_origem_id <> conta_destino_id)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;


CREATE TABLE lancamento (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    transacao_id BIGINT        NOT NULL,
    conta_id     BIGINT        NOT NULL,
    tipo         VARCHAR(10)   NOT NULL,
    valor        DECIMAL(19,2) NOT NULL,
    saldo_apos   DECIMAL(19,2) NOT NULL,
    data_hora    DATETIME(6)   NOT NULL,

    CONSTRAINT pk_lancamento PRIMARY KEY (id),
    -- Uma transação mexe em cada conta no máximo uma vez.
    CONSTRAINT uk_lancamento_transacao_conta UNIQUE (transacao_id, conta_id),
    CONSTRAINT fk_lancamento_transacao FOREIGN KEY (transacao_id) REFERENCES transacao (id),
    CONSTRAINT fk_lancamento_conta FOREIGN KEY (conta_id) REFERENCES conta (id),
    CONSTRAINT ck_lancamento_valor_positivo CHECK (valor > 0),
    CONSTRAINT ck_lancamento_saldo_apos CHECK (saldo_apos >= 0),
    CONSTRAINT ck_lancamento_tipo CHECK (tipo IN ('DEBITO', 'CREDITO'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- O extrato busca os lançamentos de uma conta num período, do mais recente para o mais antigo.
-- Este índice atende exatamente essa consulta (e também serve à chave estrangeira de conta_id).
CREATE INDEX idx_lancamento_conta_data ON lancamento (conta_id, data_hora, id);
