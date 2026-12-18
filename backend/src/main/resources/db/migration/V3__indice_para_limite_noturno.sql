-- O limite noturno soma quanto já saiu de uma conta desde as 20h:
--   SELECT SUM(valor) FROM transacao WHERE conta_origem_id = ? AND data_hora >= ?
-- Este índice atende exatamente essa consulta, sem varrer a tabela inteira.
--
-- Detalhe do MySQL: na V1, a chave estrangeira de conta_origem_id ganhou um índice automático
-- (só com essa coluna). Como o índice novo começa pela mesma coluna e também serve à chave
-- estrangeira, o MySQL apaga o automático sozinho, e não sobra índice repetido.

CREATE INDEX idx_transacao_origem_data ON transacao (conta_origem_id, data_hora);
