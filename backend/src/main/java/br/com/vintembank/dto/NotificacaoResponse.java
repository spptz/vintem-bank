package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.vintembank.entity.TipoNotificacao;
import br.com.vintembank.repository.LinhaDeNotificacao;
import io.swagger.v3.oas.annotations.media.Schema;

/** Um aviso pronto para mostrar. O valor vem separado do texto, para a tela poder ocultá-lo. */
public record NotificacaoResponse(
		Long id,
		TipoNotificacao tipo,
		@Schema(example = "Pix recebido") String titulo,
		@Schema(example = "De Maria da Silva") String mensagem,
		@Schema(description = "Nulo se o aviso não tiver um", example = "50.00") BigDecimal valor,
		@Schema(description = "Quando aconteceu (UTC)") Instant dataHora,
		boolean lida,
		@Schema(description = "true nos avisos que pedem o atalho \"Não foi você?\"") boolean seguranca,
		@Schema(description = "Para abrir o comprovante; nulo se não houver") Long transacaoId) {

	public static NotificacaoResponse de(LinhaDeNotificacao n) {
		return new NotificacaoResponse(n.id(), n.tipo(), titulo(n), mensagem(n),
				n.transacaoId() != null ? n.valorRecebido() : n.valor(), n.apareceEm(), n.lidaEm() != null,
				n.tipo().ehDeSeguranca(), n.transacaoId());
	}

	private static String titulo(LinhaDeNotificacao n) {
		return switch (n.tipo()) {
		case DINHEIRO_RECEBIDO -> n.viaPix() ? "Pix recebido" : "Transferência recebida";
		case NOVO_LOGIN -> "Novo acesso à sua conta";
		case SENHA_ALTERADA -> "Sua senha foi alterada";
		case EMAIL_ALTERADO -> "Seu e-mail foi alterado";
		case AUMENTO_DE_LIMITE_PEDIDO -> "Pedido de aumento de limite";
		case LIMITE_AUMENTADO -> "Seu limite diário aumentou";
		case CHAVE_PIX_CADASTRADA -> "Chave Pix cadastrada";
		case CHAVE_PIX_EXCLUIDA -> "Chave Pix excluída";
		};
	}

	private static String mensagem(LinhaDeNotificacao n) {
		return switch (n.tipo()) {
		case DINHEIRO_RECEBIDO -> "De " + n.nomeOrigem();
		case NOVO_LOGIN -> n.detalhe() != null ? n.detalhe() : "Aparelho não identificado";
		case SENHA_ALTERADA -> "Os outros aparelhos foram desconectados.";
		case EMAIL_ALTERADO -> "Use o novo e-mail para entrar.";
		case AUMENTO_DE_LIMITE_PEDIDO -> "O novo limite diário começa a valer em " + n.detalhe() + ".";
		case LIMITE_AUMENTADO -> "O novo limite já está valendo.";
		case CHAVE_PIX_CADASTRADA, CHAVE_PIX_EXCLUIDA -> "Tipo: " + n.detalhe() + ".";
		};
	}

}
