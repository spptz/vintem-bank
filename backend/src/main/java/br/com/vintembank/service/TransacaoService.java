package br.com.vintembank.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.Comprovante;
import br.com.vintembank.dto.ComprovanteDepositoResponse;
import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.TransacaoRepository;

@Service
public class TransacaoService {

	private final ContaRepository contas;
	private final TransacaoRepository transacoes;
	private final LancamentoRepository lancamentos;

	public TransacaoService(ContaRepository contas, TransacaoRepository transacoes,
			LancamentoRepository lancamentos) {
		this.contas = contas;
		this.transacoes = transacoes;
		this.lancamentos = lancamentos;
	}

	/**
	 * Reabre o comprovante de uma transação, desde que o usuário seja a origem ou o destino dela.
	 *
	 * Transação de outra pessoa dá a mesma resposta que transação inexistente (404). Se desse 403,
	 * alguém poderia testar ids e descobrir quais existem.
	 */
	@Transactional(readOnly = true)
	public Comprovante comprovante(Long usuarioId, Long transacaoId) {
		Long contaId = contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		Transacao transacao = transacoes.findById(transacaoId)
				.filter(encontrada -> participa(encontrada, contaId))
				.orElseThrow(() -> new RecursoNaoEncontradoException("Transação não encontrada."));

		if (transacao.getTipo() == TipoTransacao.DEPOSITO) {
			Lancamento lancamento = lancamentos.findByTransacaoIdAndContaId(transacao.getId(), contaId).orElseThrow();
			return ComprovanteDepositoResponse.de(transacao, lancamento);
		}
		return ComprovanteTransferenciaResponse.de(transacao);
	}

	private static boolean participa(Transacao transacao, Long contaId) {
		boolean ehDestino = transacao.getContaDestino().getId().equals(contaId);
		boolean ehOrigem = transacao.getContaOrigem() != null && transacao.getContaOrigem().getId().equals(contaId);
		return ehDestino || ehOrigem;
	}

}
