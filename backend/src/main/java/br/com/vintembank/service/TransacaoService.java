package br.com.vintembank.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.Comprovante;
import br.com.vintembank.dto.ComprovanteDepositoResponse;
import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.repository.CategoriaRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.TransacaoRepository;

@Service
public class TransacaoService {

	private final ContaRepository contas;
	private final TransacaoRepository transacoes;
	private final LancamentoRepository lancamentos;
	private final CategoriaRepository categorias;

	public TransacaoService(ContaRepository contas, TransacaoRepository transacoes,
			LancamentoRepository lancamentos, CategoriaRepository categorias) {
		this.contas = contas;
		this.transacoes = transacoes;
		this.lancamentos = lancamentos;
		this.categorias = categorias;
	}

	/**
	 * Reabre o comprovante de uma transação, desde que o usuário seja a origem ou o destino dela.
	 *
	 * Transação de outra pessoa dá a mesma resposta que transação inexistente (404). Se desse 403,
	 * alguém poderia testar ids e descobrir quais existem.
	 */
	@Transactional(readOnly = true)
	public Comprovante comprovante(Long usuarioId, Long transacaoId) {
		Long contaId = contaDe(usuarioId);
		Transacao transacao = buscar(transacaoId, contaId);

		if (transacao.getTipo() == TipoTransacao.DEPOSITO) {
			Lancamento lancamento = lancamentos.findByTransacaoIdAndContaId(transacao.getId(), contaId).orElseThrow();
			return ComprovanteDepositoResponse.de(transacao, lancamento);
		}
		return comprovanteDe(transacao, contaId);
	}

	/**
	 * O comprovante como esta conta o vê: a categoria só aparece para quem enviou uma transferência.
	 * @param contaId null para quem não é parte (um administrador): sem categoria
	 */
	public ComprovanteTransferenciaResponse comprovanteDe(Transacao transacao, Long contaId) {
		Categoria categoria = contaId != null && transacao.getTipo() == TipoTransacao.TRANSFERENCIA
				&& enviou(transacao, contaId)
				? categorias.daTransacao(transacao.getId()).orElse(Categoria.OUTROS)
				: null;
		return ComprovanteTransferenciaResponse.de(transacao, categoria,
				transacoes.findByEstornoDeId(transacao.getId()).orElse(null));
	}

	/** Troca a categoria de uma transferência enviada. A transação em si não muda. */
	@Transactional
	public void categorizar(Long usuarioId, Long transacaoId, Categoria categoria) {
		Long contaId = contaDe(usuarioId);
		Transacao transacao = buscar(transacaoId, contaId);
		if (transacao.getTipo() != TipoTransacao.TRANSFERENCIA || !enviou(transacao, contaId)) {
			throw new RegraDeNegocioException("Só dá para escolher a categoria do dinheiro que você enviou.");
		}
		categorias.definir(transacaoId, categoria.name());
	}

	private Transacao buscar(Long transacaoId, Long contaId) {
		return transacoes.findById(transacaoId)
				.filter(encontrada -> participa(encontrada, contaId))
				.orElseThrow(() -> new RecursoNaoEncontradoException("Transação não encontrada."));
	}

	private Long contaDe(Long usuarioId) {
		return contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
	}

	private static boolean participa(Transacao transacao, Long contaId) {
		return transacao.getContaDestino().getId().equals(contaId) || enviou(transacao, contaId);
	}

	private static boolean enviou(Transacao transacao, Long contaId) {
		return transacao.getContaOrigem() != null && transacao.getContaOrigem().getId().equals(contaId);
	}

}
