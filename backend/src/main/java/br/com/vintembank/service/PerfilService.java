package br.com.vintembank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.dto.AlterarPerfilRequest;
import br.com.vintembank.dto.ChavePixResponse;
import br.com.vintembank.dto.ContaResponse;
import br.com.vintembank.dto.EnderecoRequest;
import br.com.vintembank.dto.FotoResponse;
import br.com.vintembank.dto.MeusDadosResponse;
import br.com.vintembank.dto.PerfilResponse;
import br.com.vintembank.entity.Conta;
import br.com.vintembank.entity.Endereco;
import br.com.vintembank.entity.FotoPerfil;
import br.com.vintembank.entity.TipoChavePix;
import br.com.vintembank.entity.Usuario;
import br.com.vintembank.exception.ConflitoException;
import br.com.vintembank.exception.ContaEncerradaException;
import br.com.vintembank.exception.LoginBloqueadoException;
import br.com.vintembank.exception.RecursoNaoEncontradoException;
import br.com.vintembank.exception.RegraDeNegocioException;
import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.exception.SenhaIncorretaException;
import br.com.vintembank.repository.ChavePixRepository;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.EnderecoRepository;
import br.com.vintembank.repository.FotoPerfilRepository;
import br.com.vintembank.repository.UsuarioRepository;
import br.com.vintembank.util.Normalizacao;

/**
 * Dados cadastrais do usuário logado.
 *
 * Toda alteração trava antes a linha do usuário. O UPDATE do Hibernate grava todas as colunas, não só
 * a que mudou: sem a trava, alterar o nome no mesmo instante em que outra aba troca a senha
 * poderia gravar a senha antiga de volta.
 */
@Service
public class PerfilService {

	private final UsuarioRepository usuarios;
	private final ContaRepository contas;
	private final EnderecoRepository enderecos;
	private final FotoPerfilRepository fotos;
	private final ChavePixRepository chavesPix;
	private final ContatoService contatos;
	private final ExtratoService extrato;
	private final NotificacaoService notificacoes;
	private final TentativasDeSenha tentativas;
	private final Clock relogio;

	public PerfilService(UsuarioRepository usuarios, ContaRepository contas, EnderecoRepository enderecos,
			FotoPerfilRepository fotos, ChavePixRepository chavesPix, ContatoService contatos,
			ExtratoService extrato, NotificacaoService notificacoes, TentativasDeSenha tentativas, Clock relogio) {
		this.usuarios = usuarios;
		this.contas = contas;
		this.enderecos = enderecos;
		this.fotos = fotos;
		this.chavesPix = chavesPix;
		this.contatos = contatos;
		this.extrato = extrato;
		this.notificacoes = notificacoes;
		this.tentativas = tentativas;
		this.relogio = relogio;
	}

	@Transactional(readOnly = true)
	public PerfilResponse consultar(Long usuarioId) {
		return responder(buscar(usuarioId));
	}

	/**
	 * Altera o nome, o e-mail ou os dois; o que vier null fica como está.
	 *
	 * O e-mail também é o login. Por isso trocá-lo pede a senha (quem pegar um celular desbloqueado não
	 * toma o login para si) e ele continua único. Se duas pessoas pedirem o mesmo e-mail ao mesmo tempo,
	 * o UNIQUE do banco barra a segunda, e ela também recebe 409.
	 *
	 * noRollbackFor: com a senha errada, o contador de tentativas precisa ficar salvo.
	 */
	@Transactional(noRollbackFor = { SenhaIncorretaException.class, LoginBloqueadoException.class })
	public PerfilResponse alterar(Long usuarioId, AlterarPerfilRequest pedido) {
		if (pedido.nome() == null && pedido.email() == null) {
			throw new RequisicaoInvalidaException("Informe o nome ou o e-mail para alterar.");
		}
		Usuario usuario = travarParaAlterar(usuarioId);
		// Tudo o que pode dar errado vem antes do nome: se a senha não conferir, nada do pedido é salvo.
		if (pedido.email() != null) {
			alterarEmail(usuario, Normalizacao.email(pedido.email()), pedido.senhaAtual());
		}
		if (pedido.nome() != null) {
			usuario.alterarNome(pedido.nome());
		}
		return responder(usuario);
	}

	private void alterarEmail(Usuario usuario, String email, String senhaAtual) {
		if (email.equals(usuario.getEmail())) {
			return; // não mudou, então não há o que confirmar
		}
		if (senhaAtual == null || senhaAtual.isBlank()) {
			throw new RequisicaoInvalidaException("Informe a senha atual para trocar o e-mail.");
		}
		// A senha vem antes da busca: sem ela, ninguém usa esta rota para descobrir quem tem cadastro.
		tentativas.conferirSenha(usuario, senhaAtual, "senhaAtual");
		if (usuarios.existsByEmailAndIdNot(email, usuario.getId())) {
			throw new ConflitoException("Já existe uma conta com este e-mail.");
		}
		exigirQueNaoSejaChavePix(usuario, TipoChavePix.EMAIL, "Seu e-mail é uma chave Pix.");
		usuario.alterarEmail(email);
		notificacoes.emailAlterado(contaDe(usuario.getId()));
	}

	@Transactional
	public PerfilResponse salvarTelefone(Long usuarioId, String telefone) {
		Usuario usuario = travarParaAlterar(usuarioId);
		String novo = Normalizacao.somenteDigitos(telefone);
		if (!novo.equals(usuario.getTelefone())) {
			exigirQueNaoSejaChavePix(usuario, TipoChavePix.TELEFONE, "Seu telefone é uma chave Pix.");
			usuario.alterarTelefone(novo);
		}
		return responder(usuario);
	}

	/** Excluir o que não existe não é erro: o resultado que a pessoa queria já é esse. */
	@Transactional
	public void excluirTelefone(Long usuarioId) {
		Usuario usuario = travarParaAlterar(usuarioId);
		exigirQueNaoSejaChavePix(usuario, TipoChavePix.TELEFONE, "Seu telefone é uma chave Pix.");
		usuario.alterarTelefone(null);
	}

	/** Adiciona ou substitui o endereço inteiro. */
	@Transactional
	public PerfilResponse salvarEndereco(Long usuarioId, EnderecoRequest pedido) {
		Usuario usuario = travarParaAlterar(usuarioId);
		enderecos.save(new Endereco(usuarioId, Normalizacao.somenteDigitos(pedido.cep()), pedido.logradouro(),
				pedido.numero(), pedido.complemento(), pedido.bairro(), pedido.cidade(), pedido.uf()));
		return responder(usuario);
	}

	@Transactional
	public void excluirEndereco(Long usuarioId) {
		travarParaAlterar(usuarioId);
		enderecos.deleteById(usuarioId);
	}

	/** @param jpeg já conferido e gerado pelo ProcessadorDeFoto, nunca o arquivo recebido */
	@Transactional
	public FotoResponse salvarFoto(Long usuarioId, byte[] jpeg) {
		Usuario usuario = travarParaAlterar(usuarioId);
		fotos.save(new FotoPerfil(usuarioId, jpeg));
		// O MySQL guarda até microssegundos. Cortando aqui, o valor é o mesmo agora e quando lido do banco.
		usuario.registrarFoto(Instant.now(relogio).truncatedTo(ChronoUnit.MICROS));
		return new FotoResponse(usuario.getFotoAtualizadaEm());
	}

	@Transactional(readOnly = true)
	public byte[] foto(Long usuarioId) {
		return fotos.findById(usuarioId).map(FotoPerfil::getConteudo)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Você ainda não tem foto de perfil."));
	}

	@Transactional
	public void excluirFoto(Long usuarioId) {
		travarParaAlterar(usuarioId).registrarFoto(null);
		fotos.deleteById(usuarioId);
	}

	/** Cadastro, conta e histórico completo, para o usuário baixar. */
	@Transactional(readOnly = true)
	public MeusDadosResponse meusDados(Long usuarioId) {
		Usuario usuario = buscar(usuarioId);
		Conta conta = contaDe(usuarioId);
		return new MeusDadosResponse(Instant.now(relogio).truncatedTo(ChronoUnit.SECONDS), usuario.getCriadoEm(),
				responder(usuario), fotos.findById(usuarioId).map(FotoPerfil::getConteudo).orElse(null),
				chavesPix.findByContaIdOrderById(conta.getId()).stream().map(ChavePixResponse::de).toList(),
				contatos.salvos(conta.getId()),
				ContaResponse.de(conta), extrato.historicoCompleto(conta.getId()), notificacoes.todas(conta.getId()));
	}

	/** Uma chave sempre repete o dado do cadastro. Se ele mudasse sozinho, a chave apontaria para um dado antigo. */
	private void exigirQueNaoSejaChavePix(Usuario usuario, TipoChavePix tipo, String motivo) {
		if (chavesPix.existsByContaIdAndTipo(contaDe(usuario.getId()).getId(), tipo)) {
			throw new RegraDeNegocioException(motivo + " Exclua a chave antes de mudar.");
		}
	}

	private PerfilResponse responder(Usuario usuario) {
		return PerfilResponse.de(usuario, contaDe(usuario.getId()), enderecos.findById(usuario.getId()).orElse(null));
	}

	private Usuario buscar(Long usuarioId) {
		return usuarios.findById(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " não existe."));
	}

	/** Depois de encerrar a conta, o token de acesso ainda vale por alguns minutos; os dados já não mudam. */
	private Usuario travarParaAlterar(Long usuarioId) {
		Usuario usuario = usuarios.travarPorId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " não existe."));
		if (contaDe(usuarioId).estaEncerrada()) {
			throw new ContaEncerradaException();
		}
		return usuario;
	}

	private Conta contaDe(Long usuarioId) {
		return contas.findByUsuarioId(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
	}

}
