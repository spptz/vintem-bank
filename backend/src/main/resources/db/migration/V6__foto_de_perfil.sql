-- Foto de perfil, sempre um JPEG quadrado e pequeno gerado pela própria API.
--
-- O conteúdo fica numa tabela à parte: o usuário é lido em quase toda requisição, e assim
-- ninguém carrega uma imagem sem precisar. Em usuario fica só a data, que responde a duas perguntas:
-- "tem foto?" e "mudou desde a última vez que baixei?".

ALTER TABLE usuario
    ADD COLUMN foto_atualizada_em DATETIME(6) NULL COMMENT 'Quando a foto atual foi salva (UTC); nulo se não há foto';

CREATE TABLE foto_perfil (
    usuario_id BIGINT     NOT NULL,
    conteudo   MEDIUMBLOB NOT NULL COMMENT 'JPEG',

    CONSTRAINT pk_foto_perfil PRIMARY KEY (usuario_id),
    CONSTRAINT fk_foto_perfil_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
