package br.com.vintembank.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.ContaResponse;
import br.com.vintembank.repository.ContaRepository;

@Service
public class ContaService {

	private final ContaRepository contas;

	public ContaService(ContaRepository contas) {
		this.contas = contas;
	}

	/** Conta BLOQUEADA também pode consultar; só não movimenta dinheiro. */
	@Transactional(readOnly = true)
	public ContaResponse consultar(Long usuarioId) {
		return contas.findByUsuarioId(usuarioId)
				.map(ContaResponse::de)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
	}

}
