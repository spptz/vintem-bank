-- Avisos que aparecem no sininho do site: dinheiro que chegou e mudanças na segurança da conta.
--
-- Cada aviso é gravado na mesma transação da operação que o causou: se ela for desfeita, o aviso some junto.
-- A ligação é com a conta, e não com o usuário, por causa das travas: uma transferência já trava as duas
-- contas, e travar também o usuário depois delas inverteria a ordem do resto do sistema (usuário, depois
-- conta), o que poderia causar deadlock.

CREATE TABLE notificacao (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    conta_id     BIGINT        NOT NULL,
    tipo         VARCHAR(30)   NOT NULL,
    transacao_id BIGINT        NULL COMMENT 'Só em dinheiro recebido',
    valor        DECIMAL(19,2) NULL COMMENT 'Só nos avisos de limite; o do dinheiro recebido é o da transação',
    detalhe      VARCHAR(60)   NULL COMMENT 'Ex.: "Chrome no Windows". Nunca um dado pessoal',
    aparece_em   DATETIME(6)   NOT NULL COMMENT 'Pode estar no futuro: o aviso fica escondido até lá',
    lida_em      DATETIME(6)   NULL,

    CONSTRAINT pk_notificacao PRIMARY KEY (id),
    CONSTRAINT fk_notificacao_conta FOREIGN KEY (conta_id) REFERENCES conta (id),
    CONSTRAINT fk_notificacao_transacao FOREIGN KEY (transacao_id) REFERENCES transacao (id),
    CONSTRAINT ck_notificacao_tipo CHECK (tipo IN (
        'DINHEIRO_RECEBIDO', 'NOVO_LOGIN', 'SENHA_ALTERADA', 'EMAIL_ALTERADO', 'AUMENTO_DE_LIMITE_PEDIDO',
        'LIMITE_AUMENTADO', 'CHAVE_PIX_CADASTRADA', 'CHAVE_PIX_EXCLUIDA')),
    CONSTRAINT ck_notificacao_transacao CHECK ((tipo = 'DINHEIRO_RECEBIDO') = (transacao_id IS NOT NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Serve à lista e à contagem de não lidas, que o site repete a cada 30 segundos.
CREATE INDEX idx_notificacao_conta ON notificacao (conta_id, aparece_em, lida_em);

-- Para a limpeza diária das antigas.
CREATE INDEX idx_notificacao_aparece_em ON notificacao (aparece_em);
