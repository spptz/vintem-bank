package br.com.vintembank.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.ContaResponse;
import br.com.vintembank.dto.TitularResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.repository.ContaRepository;

@Service
public class ContaService {

	private final ContaRepository contas;
	private final LimiteDeConsultas limiteDeConsultas;

	public ContaService(ContaRepository contas, LimiteDeConsultas limiteDeConsultas) {
		this.contas = contas;
		this.limiteDeConsultas = limiteDeConsultas;
	}

	/** Conta BLOQUEADA também pode consultar; só não movimenta dinheiro. */
	@Transactional(readOnly = true)
	public ContaResponse consultar(Long usuarioId) {
		return contas.findByUsuarioId(usuarioId)
				.map(ContaResponse::de)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
	}

	/**
	 * A tela "para quem você está enviando": mostra o titular antes da confirmação, como no Pix,
	 * para o usuário perceber se digitou a conta errada.
	 *
	 * Só devolve dados de contas que podem receber. Para as outras, não mostra nome nem CPF.
	 */
	@Transactional(readOnly = true)
	public TitularResponse buscarDestinatario(Long usuarioId, String numero) {
		return TitularResponse.de(destinatario(usuarioId, numero));
	}

	/** A conta de outra pessoa que pode receber, com o titular carregado. */
	@Transactional(readOnly = true)
	public Conta destinatario(Long usuarioId, String numero) {
		if (!GeradorNumeroConta.ehValido(numero)) {
			throw new RequisicaoInvalidaException("Número de conta inválido. Confira os dígitos (formato 000000-0).");
		}
		Conta conta = limiteDeConsultas.buscar(usuarioId, () -> contas.buscarComTitular(numero)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada.")));
		if (conta.getUsuario().getId().equals(usuarioId)) {
			throw new RegraDeNegocioException("Esta é a sua própria conta. Informe a conta de quem vai receber.");
		}
		conta.garantirQuePodeReceber();
		return conta;
	}

}
