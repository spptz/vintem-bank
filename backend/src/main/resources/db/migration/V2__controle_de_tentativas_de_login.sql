-- Limite de tentativas de login: depois de N senhas erradas seguidas, o login fica bloqueado por um tempo.
-- Nunca altere uma migration já aplicada: mudanças no banco sempre entram numa migration nova, como esta.

ALTER TABLE usuario
    ADD COLUMN falhas_login  INT         NOT NULL DEFAULT 0 COMMENT 'Senhas erradas seguidas desde o último login certo',
    ADD COLUMN bloqueado_ate DATETIME(6) NULL               COMMENT 'Até quando o login fica bloqueado (UTC)',
    ADD CONSTRAINT ck_usuario_falhas_login CHECK (falhas_login >= 0);
