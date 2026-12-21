-- Painel de administração: papel de administrador, bloqueio de contas, estorno e o registro do que o
-- administrador faz.

-- Quem vira administrador: só por um comando no servidor (scripts/servidor/admin.sh), nunca pelo site.
ALTER TABLE usuario
    ADD COLUMN papel VARCHAR(10) NOT NULL DEFAULT 'CLIENTE',
    ADD CONSTRAINT ck_usuario_papel CHECK (papel IN ('CLIENTE', 'ADMIN'));

-- O estorno é uma transação nova, no sentido contrário, que aponta para a original. A original nunca muda.
-- O UNIQUE em estorno_de garante, no próprio banco, que uma transferência é estornada no máximo uma vez.
ALTER TABLE transacao
    DROP CHECK ck_transacao_tipo,
    DROP CHECK ck_transacao_origem;

ALTER TABLE transacao
    ADD COLUMN estorno_de BIGINT NULL COMMENT 'A transferência que este estorno devolve',
    ADD CONSTRAINT uk_transacao_estorno_de UNIQUE (estorno_de),
    ADD CONSTRAINT fk_transacao_estorno_de FOREIGN KEY (estorno_de) REFERENCES transacao (id),
    ADD CONSTRAINT ck_transacao_tipo CHECK (tipo IN ('DEPOSITO', 'TRANSFERENCIA', 'ESTORNO')),
    ADD CONSTRAINT ck_transacao_origem CHECK (
        (tipo = 'DEPOSITO' AND conta_origem_id IS NULL)
        OR (tipo IN ('TRANSFERENCIA', 'ESTORNO') AND conta_origem_id IS NOT NULL
            AND conta_origem_id <> conta_destino_id)),
    ADD CONSTRAINT ck_transacao_estorno CHECK ((tipo = 'ESTORNO') = (estorno_de IS NOT NULL));

-- Novos avisos: o estorno para os dois lados e o bloqueio da conta.
ALTER TABLE notificacao
    DROP CHECK ck_notificacao_tipo,
    DROP CHECK ck_notificacao_transacao;

ALTER TABLE notificacao
    ADD CONSTRAINT ck_notificacao_tipo CHECK (tipo IN (
        'DINHEIRO_RECEBIDO', 'NOVO_LOGIN', 'SENHA_ALTERADA', 'EMAIL_ALTERADO', 'AUMENTO_DE_LIMITE_PEDIDO',
        'LIMITE_AUMENTADO', 'CHAVE_PIX_CADASTRADA', 'CHAVE_PIX_EXCLUIDA', 'ESTORNO_RECEBIDO', 'ESTORNO_DEBITADO',
        'CONTA_BLOQUEADA', 'CONTA_DESBLOQUEADA')),
    ADD CONSTRAINT ck_notificacao_transacao CHECK (
        (tipo IN ('DINHEIRO_RECEBIDO', 'ESTORNO_RECEBIDO', 'ESTORNO_DEBITADO')) = (transacao_id IS NOT NULL));

-- Tudo o que um administrador faz, inclusive só olhar o extrato de alguém. Como transacao e lancamento,
-- nunca é alterado nem apagado.
CREATE TABLE acao_admin (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    admin_id     BIGINT       NOT NULL COMMENT 'O usuário administrador que fez',
    tipo         VARCHAR(20)  NOT NULL,
    conta_id     BIGINT       NOT NULL COMMENT 'A conta afetada ou consultada',
    transacao_id BIGINT       NULL     COMMENT 'No estorno, a transferência estornada; ao ver um comprovante, ele',
    motivo       VARCHAR(200) NULL,
    data_hora    DATETIME(6)  NOT NULL,

    CONSTRAINT pk_acao_admin PRIMARY KEY (id),
    CONSTRAINT fk_acao_admin_admin FOREIGN KEY (admin_id) REFERENCES usuario (id),
    CONSTRAINT fk_acao_admin_conta FOREIGN KEY (conta_id) REFERENCES conta (id),
    CONSTRAINT fk_acao_admin_transacao FOREIGN KEY (transacao_id) REFERENCES transacao (id),
    CONSTRAINT ck_acao_admin_tipo CHECK (tipo IN ('VER_EXTRATO', 'VER_COMPROVANTE', 'BLOQUEAR', 'DESBLOQUEAR', 'ESTORNAR')),
    -- O que muda alguma coisa sempre diz por quê.
    CONSTRAINT ck_acao_admin_motivo CHECK ((tipo IN ('BLOQUEAR', 'DESBLOQUEAR', 'ESTORNAR')) = (motivo IS NOT NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX idx_acao_admin_conta ON acao_admin (conta_id, data_hora);
CREATE INDEX idx_acao_admin_data ON acao_admin (data_hora);
