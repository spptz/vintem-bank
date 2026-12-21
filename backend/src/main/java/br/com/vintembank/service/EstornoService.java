package br.com.vintembank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.entity.AcaoAdmin;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Lancamento;
import br.com.vintembank.entity.TipoAcaoAdmin;
import br.com.vintembank.entity.TipoTransacao;
import br.com.vintembank.entity.Transacao;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.repository.AcaoAdminRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.LancamentoRepository;
import br.com.vintembank.repository.TransacaoRepository;
import br.com.vintembank.repository.UsuarioRepository;

/**
 * Devolve uma transferência. O estorno é uma transação nova, no sentido contrário, e a original nunca muda:
 * quem olhar o extrato vê as duas, e o histórico continua contando o que de fato aconteceu.
 */
@Service
public class EstornoService {

	private static final Logger log = LoggerFactory.getLogger(EstornoService.class);

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final TransacaoRepository transacoes;
	private final LancamentoRepository lancamentos;
	private final AcaoAdminRepository acoes;
	private final NotificacaoService notificacoes;
	private final TransacaoService comprovantes;
	private final Clock relogio;

	public EstornoService(UsuarioRepository usuarios, ContaRepository contas, TransacaoRepository transacoes,
			LancamentoRepository lancamentos, AcaoAdminRepository acoes, NotificacaoService notificacoes,
			TransacaoService comprovantes, Clock relogio) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.transacoes = transacoes;
		this.lancamentos = lancamentos;
		this.acoes = acoes;
		this.notificacoes = notificacoes;
		this.comprovantes = comprovantes;
		this.relogio = relogio;
	}

	/**
	 * Travas na mesma ordem do resto do sistema: o usuário (o administrador) antes das contas, e as contas
	 * em ordem crescente de id, como na transferência. Duas tentativas de estornar a mesma transferência
	 * passam uma de cada vez, e a segunda encontra o estorno da primeira.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ResultadoIdempotente<ComprovanteTransferenciaResponse> estornar(Long adminId, Long transacaoId,
			String motivo, String chaveIdempotencia) {
		Usuario admin = usuarios.travarPorId(adminId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + adminId + " não existe."));
		Transacao original = transacoes.findById(transacaoId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Transação não encontrada."));
		if (original.getTipo() != TipoTransacao.TRANSFERENCIA) {
			throw new RegraDeNegocioException("Só transferências podem ser estornadas.");
		}

		Long recebeuId = original.getContaDestino().getId(); // vai devolver
		Long enviouId = original.getContaOrigem().getId(); // vai receber de volta
		Conta primeira = travar(Math.min(recebeuId, enviouId));
		Conta segunda = travar(Math.max(recebeuId, enviouId));
		Conta devolve = primeira.getId().equals(recebeuId) ? primeira : segunda;
		Conta recebeDeVolta = devolve == primeira ? segunda : primeira;

		Optional<Transacao> mesmaChave = transacoes.findByChaveIdempotencia(chaveIdempotencia);
		if (mesmaChave.isPresent()) {
			return repeticao(mesmaChave.get(), original);
		}
		if (transacoes.findByEstornoDeId(original.getId()).isPresent()) {
			throw new ConflitoException("Esta transferência já foi estornada.");
		}

		devolve.debitarNoEstorno(original.getValor());
		recebeDeVolta.creditarNoEstorno(original.getValor());
		Instant agora = Instant.now(relogio).truncatedTo(ChronoUnit.MICROS);
		Transacao estorno = transacoes.save(Transacao.estorno(original, agora, chaveIdempotencia));
		lancamentos.save(Lancamento.debito(estorno, devolve, estorno.getValor()));
		lancamentos.save(Lancamento.credito(estorno, recebeDeVolta, estorno.getValor()));
		acoes.save(new AcaoAdmin(admin, TipoAcaoAdmin.ESTORNAR, devolve, original, motivo, agora));
		notificacoes.estorno(estorno);

		log.info("Estorno: transação {} devolveu a {}, pelo administrador {}", estorno.getId(), original.getId(),
				adminId);
		return ResultadoIdempotente.novo(comprovantes.comprovanteDe(estorno, null));
	}

	private ResultadoIdempotente<ComprovanteTransferenciaResponse> repeticao(Transacao anterior, Transacao original) {
		boolean mesmoEstorno = anterior.getEstornoDe() != null && anterior.getEstornoDe().getId().equals(original.getId());
		if (!mesmoEstorno) {
			throw new ConflitoException("Esta chave de idempotência já foi usada em outra operação. "
					+ "Gere uma chave nova para cada operação.");
		}
		return ResultadoIdempotente.repeticao(comprovantes.comprovanteDe(anterior, null));
	}

	private Conta travar(Long contaId) {
		return contas.travarPorId(contaId)
				.orElseThrow(() -> new IllegalStateException("Conta " + contaId + " sumiu durante o estorno."));
	}

}
