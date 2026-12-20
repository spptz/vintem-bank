-- Avisos no celular e no computador (Web Push), mesmo com o site fechado.

-- Os aparelhos que pediram para receber. O endereço (endpoint) é do serviço de push do aparelho (Apple,
-- Google, Mozilla, Microsoft), e quem o conhece consegue mandar mensagens para ele: não aparece em log.
-- p256dh e auth são as chaves com que cada mensagem é cifrada; só o aparelho consegue abri-la.
CREATE TABLE inscricao_push (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    conta_id      BIGINT        NOT NULL,
    endpoint      VARCHAR(1000) NOT NULL,
    endpoint_hash CHAR(64)      NOT NULL COMMENT 'SHA-256 do endpoint: um índice único não cabe em 1000 caracteres',
    p256dh        VARCHAR(100)  NOT NULL COMMENT 'Chave pública do aparelho, em base64url',
    auth          VARCHAR(50)   NOT NULL COMMENT 'Segredo do aparelho, em base64url',
    criada_em     DATETIME(6)   NOT NULL,

    CONSTRAINT pk_inscricao_push PRIMARY KEY (id),
    CONSTRAINT uk_inscricao_push_endpoint UNIQUE (endpoint_hash),
    CONSTRAINT fk_inscricao_push_conta FOREIGN KEY (conta_id) REFERENCES conta (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Um aviso ainda por enviar aos aparelhos. O envio acontece depois da transação, ou quando um aviso com data
-- no futuro chega à hora dele. Os que já existiam não são enviados.
ALTER TABLE notificacao
    ADD COLUMN push_pendente BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_notificacao_push ON notificacao (push_pendente, aparece_em);
