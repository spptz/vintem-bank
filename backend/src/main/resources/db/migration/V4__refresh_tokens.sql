-- Refresh tokens: permitem renovar o token de acesso (10 min) sem pedir a senha de novo.
--
-- Cada login cria uma "família" (uma sessão). A cada renovação, o refresh token usado é marcado
-- e um novo, da mesma família, é emitido (rotação). Se um token já usado aparecer de novo,
-- é sinal de que alguém o copiou: a família inteira é revogada.
--
-- Nunca guardamos o token em si, só o hash SHA-256 dele. Quem ler esta tabela não consegue usá-los.

CREATE TABLE refresh_token (
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    usuario_id       BIGINT      NOT NULL,
    familia          CHAR(36)    NOT NULL COMMENT 'UUID da sessão: todos os tokens de um mesmo login',
    hash_token       CHAR(64)    NOT NULL COMMENT 'SHA-256 do token, em hexadecimal',
    criado_em        DATETIME(6) NOT NULL,
    expira_em        DATETIME(6) NOT NULL COMMENT 'Fim da validade deste token (inatividade)',
    sessao_expira_em DATETIME(6) NOT NULL COMMENT 'Fim da sessão, mesmo com uso (máximo absoluto)',
    usado_em         DATETIME(6) NULL     COMMENT 'Quando foi trocado por um novo',
    revogado_em      DATETIME(6) NULL     COMMENT 'Quando foi invalidado (logout ou suspeita de roubo)',

    CONSTRAINT pk_refresh_token PRIMARY KEY (id),
    CONSTRAINT uk_refresh_token_hash UNIQUE (hash_token),
    CONSTRAINT fk_refresh_token_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Para revogar uma sessão inteira de uma vez.
CREATE INDEX idx_refresh_token_familia ON refresh_token (familia);
