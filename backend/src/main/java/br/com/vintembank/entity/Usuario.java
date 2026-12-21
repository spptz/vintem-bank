package br.com.vintembank.entity;

import java.time.Duration;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String nome;

	/** Somente os 11 dígitos. */
	@Column(nullable = false, columnDefinition = "char(11)")
	private String cpf;

	/** Sempre em minúsculas. */
	@Column(nullable = false, length = 254)
	private String email;

	@Column(name = "senha_hash", nullable = false, length = 100)
	private String senhaHash;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	/** Senhas erradas seguidas desde o último login certo. */
	@Column(name = "falhas_login", nullable = false)
	private int falhasLogin;

	/** Até quando o login fica bloqueado. Nulo quando não há bloqueio. */
	@Column(name = "bloqueado_ate")
	private Instant bloqueadoAte;

	/** DDD e número, somente dígitos. Nulo quando não cadastrado. */
	@Column(length = 11)
	private String telefone;

	/** Quando a foto de perfil atual foi salva. Nulo se não há foto. O conteúdo fica em FotoPerfil. */
	@Column(name = "foto_atualizada_em")
	private Instant fotoAtualizadaEm;

	/** Só leitura: quem muda é o comando scripts/servidor/admin.sh, direto no banco. */
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10, insertable = false, updatable = false)
	private Papel papel = Papel.CLIENTE;

	/** Exigido pelo JPA. Não use no código da aplicação. */
	protected Usuario() {
	}

	public Usuario(String nome, String cpf, String email, String senhaHash) {
		this.nome = nome;
		this.cpf = cpf;
		this.email = email;
		this.senhaHash = senhaHash;
		this.criadoEm = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public boolean ehAdmin() {
		return papel == Papel.ADMIN;
	}

	public String getNome() {
		return nome;
	}

	public String getCpf() {
		return cpf;
	}

	public String getEmail() {
		return email;
	}

	public String getSenhaHash() {
		return senhaHash;
	}

	public String getTelefone() {
		return telefone;
	}

	public Instant getFotoAtualizadaEm() {
		return fotoAtualizadaEm;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

	public int getFalhasLogin() {
		return falhasLogin;
	}

	public Instant getBloqueadoAte() {
		return bloqueadoAte;
	}

	// ---------- alterações do perfil ----------

	public void alterarNome(String novoNome) {
		this.nome = novoNome;
	}

	/** @param novoEmail já normalizado, em minúsculas */
	public void alterarEmail(String novoEmail) {
		this.email = novoEmail;
	}

	/** @param novoTelefone somente dígitos, ou null para excluir */
	public void alterarTelefone(String novoTelefone) {
		this.telefone = novoTelefone;
	}

	/** @param quando null para dizer que não há mais foto */
	public void registrarFoto(Instant quando) {
		this.fotoAtualizadaEm = quando;
	}

	public void alterarSenha(String novaSenhaHash) {
		this.senhaHash = novaSenhaHash;
	}

	// ---------- regras do limite de tentativas de login ----------
	// Ficam na própria entidade porque mexem só nos dados dela. Assim dá para testá-las sem banco.

	public boolean loginBloqueado(Instant agora) {
		return bloqueadoAte != null && agora.isBefore(bloqueadoAte);
	}

	/**
	 * Conta uma senha errada. Ao atingir o limite, bloqueia o login até "agora + duração" e zera o contador,
	 * para o usuário ter outra rodada completa de tentativas quando o bloqueio acabar.
	 *
	 * @return true se esta falha causou o bloqueio
	 */
	public boolean registrarFalhaDeLogin(Instant agora, int tentativasMaximas, Duration duracaoDoBloqueio) {
		falhasLogin++;
		if (falhasLogin < tentativasMaximas) {
			return false;
		}
		falhasLogin = 0;
		bloqueadoAte = agora.plus(duracaoDoBloqueio);
		return true;
	}

	public void registrarLoginComSucesso() {
		falhasLogin = 0;
		bloqueadoAte = null;
	}

}
