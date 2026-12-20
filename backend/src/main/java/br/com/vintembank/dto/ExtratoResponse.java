package br.com.vintembank.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.TipoLancamento;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Uma página do extrato.
 *
 * Não devolvemos o Page do Spring direto: o próprio Spring Data avisa que o formato JSON dele
 * pode mudar entre versões. Com um record nosso, o contrato da API fica sob nosso controle.
 */
public record ExtratoResponse(
		List<Item> itens,
		@Schema(description = "Página atual (começa em 1)", example = "1") int pagina,
		@Schema(description = "Itens por página", example = "20") int tamanho,
		@Schema(description = "Total de lançamentos no período", example = "42") long totalItens,
		@Schema(description = "Total de páginas", example = "3") int totalPaginas,
		Periodo periodo) {

	/** Uma linha do extrato. */
	public record Item(
			Long lancamentoId,
			@Schema(description = "Para reabrir o comprovante em GET /transacoes/{id}") Long transacaoId,
			@Schema(description = "Data e hora (UTC)") Instant dataHora,
			@Schema(description = "CREDITO (entrou) ou DEBITO (saiu)") TipoLancamento tipo,
			@Schema(example = "Transferência enviada para Bruno Souza") String descricao,
			@Schema(example = "250.00") BigDecimal valor,
			@Schema(description = "Saldo logo depois deste lançamento", example = "750.00") BigDecimal saldoApos,
			@Schema(description = "A outra pessoa da transferência; nulo em depósitos") Contraparte contraparte,
			@Schema(description = "Recado de quem enviou; nulo se não houver") String comentario,
			@Schema(description = "A categoria que você deu; nula no que entrou") Categoria categoria) {
	}

	/** Só nome e conta: o CPF, mesmo mascarado, fica para o comprovante. */
	public record Contraparte(
			@Schema(example = "Bruno Souza") String nome,
			@Schema(example = "569980-0") String conta) {
	}

	/** O período consultado, já com as datas padrão preenchidas. */
	public record Periodo(
			@Schema(example = "2026-11-19") LocalDate inicio,
			@Schema(example = "2026-12-18") LocalDate fim) {
	}

}
