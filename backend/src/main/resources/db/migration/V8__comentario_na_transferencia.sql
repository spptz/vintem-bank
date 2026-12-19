-- Um recado opcional de quem envia para quem recebe, como no Pix. Faz parte do registro da transação,
-- então, como o resto dela, nunca é alterado nem apagado.

ALTER TABLE transacao
    ADD COLUMN comentario VARCHAR(140) NULL;
