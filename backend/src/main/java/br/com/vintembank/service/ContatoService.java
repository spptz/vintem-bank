package br.com.vintembank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.ContatoResponse;
import br.com.vintembank.dto.ContatosResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Contato;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.exception.ContaEncerradaException;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.ContatoRepository;
import br.com.vintembank.repository.TransacaoRepository;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Contatos salvos e recentes, para a tela de transferir.
 *
 * Um contato é só um atalho para preencher o destino. A transferência continua passando pela tela de
 * confirmação, que busca de novo o nome e o CPF mascarado do titular.
 */
@Service
public class ContatoService {

	static final int MAXIMO_DE_CONTATOS = 50;
	private static final int QUANTOS_RECENTES = 6;

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final ContatoRepository contatos;
	private final TransacaoRepository transacoes;
	private final ContaService contaService;
	private final Clock relogio;

	public ContatoService(UsuarioRepository usuarios, ContaRepository contas, ContatoRepository contatos,
			TransacaoRepository transacoes, ContaService contaService, Clock relogio) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.contatos = contatos;
		this.transacoes = transacoes;
		this.contaService = contaService;
		this.relogio = relogio;
	}

	@Transactional(readOnly = true)
	public ContatosResponse listar(Long usuarioId) {
		Long contaId = contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		return new ContatosResponse(
				contatos.listar(contaId).stream().map(ContatoResponse::de).toList(),
				transacoes.destinatariosRecentes(contaId, PageRequest.of(0, QUANTOS_RECENTES)));
	}

	/** O usuário fica travado, para dois cadastros simultâneos não passarem juntos do máximo. */
	@Transactional
	public ContatoResponse salvar(Long usuarioId, String numero, String apelido) {
		Conta minha = travarEBuscar(usuarioId);
		// A mesma busca da transferência: recusa a própria conta e a que não recebe, e conta as sem resultado.
		// Sem isso, salvar contatos seria um jeito de descobrir nomes sem passar pelo limite.
		Conta outra = contaService.destinatario(usuarioId, numero);

		if (contatos.existsByContaIdAndContaContatoId(minha.getId(), outra.getId())) {
			throw new ConflitoException("Esta conta já está nos seus contatos.");
		}
		if (contatos.countByContaId(minha.getId()) >= MAXIMO_DE_CONTATOS) {
			throw new RegraDeNegocioException(
					"Você já tem %d contatos, o máximo. Exclua um para salvar outro.".formatted(MAXIMO_DE_CONTATOS));
		}
		Instant agora = Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
		return ContatoResponse.de(contatos.save(new Contato(minha, outra, apelido, agora)));
	}

	@Transactional
	public ContatoResponse renomear(Long usuarioId, Long contatoId, String apelido) {
		Contato contato = meuContato(usuarioId, contatoId);
		contato.renomear(apelido);
		return ContatoResponse.de(contato);
	}

	@Transactional
	public void excluir(Long usuarioId, Long contatoId) {
		contatos.delete(meuContato(usuarioId, contatoId));
	}

	/** Para o usuário baixar os próprios dados. */
	@Transactional(readOnly = true)
	public List<ContatoResponse> salvos(Long contaId) {
		return contatos.listar(contaId).stream().map(ContatoResponse::de).toList();
	}

	private Contato meuContato(Long usuarioId, Long contatoId) {
		return contatos.findByIdAndContaId(contatoId, travarEBuscar(usuarioId).getId())
				.orElseThrow(() -> new RecursoNaoEncontradoException("Contato não encontrado."));
	}

	private Conta travarEBuscar(Long usuarioId) {
		usuarios.travarPorId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " não existe."));
		Conta conta = contas.findByUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		if (conta.estaEncerrada()) {
			throw new ContaEncerradaException();
		}
		return conta;
	}

}
