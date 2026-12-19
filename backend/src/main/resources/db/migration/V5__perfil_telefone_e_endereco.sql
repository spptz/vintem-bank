-- Dados de contato do perfil. Os dois são opcionais: a pessoa pode adicionar, alterar e excluir.

ALTER TABLE usuario
    ADD COLUMN telefone VARCHAR(11) NULL COMMENT 'DDD e número, somente dígitos (10 ou 11)',
    ADD CONSTRAINT ck_usuario_telefone CHECK (telefone REGEXP '^[0-9]{10,11}$');

-- O endereço fica em tabela própria, e não em colunas do usuário, porque ele existe inteiro ou não existe.
-- Assim cada campo obrigatório pode ser NOT NULL, e "excluir o endereço" é apagar uma linha.
-- A chave primária é o próprio usuario_id: o banco garante no máximo um endereço por pessoa.

CREATE TABLE endereco (
    usuario_id  BIGINT       NOT NULL,
    cep         CHAR(8)      NOT NULL COMMENT 'Somente dígitos',
    logradouro  VARCHAR(150) NOT NULL,
    numero      VARCHAR(10)  NOT NULL COMMENT 'Texto, porque existe "S/N" e "120A"',
    complemento VARCHAR(60)  NULL,
    bairro      VARCHAR(80)  NOT NULL,
    cidade      VARCHAR(80)  NOT NULL,
    uf          CHAR(2)      NOT NULL,

    CONSTRAINT pk_endereco PRIMARY KEY (usuario_id),
    CONSTRAINT fk_endereco_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_endereco_cep CHECK (cep REGEXP '^[0-9]{8}$')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
