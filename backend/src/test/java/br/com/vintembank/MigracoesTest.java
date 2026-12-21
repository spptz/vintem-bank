package br.com.vintembank;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confere se as migrations criam o banco e se as regras gravadas nele (CHECK, UNIQUE) funcionam.
 * Cada teste roda numa transação desfeita no fim, então um não interfere no outro.
 */
@TesteDeIntegracao
@Transactional
class MigracoesTest {

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void criaAsQuatroTabelas() {
		List<String> tabelas = jdbc.queryForList("""
				SELECT table_name FROM information_schema.tables
				WHERE table_schema = DATABASE()
				  AND table_name IN ('usuario', 'conta', 'transacao', 'lancamento')
				""", String.class);

		assertThat(tabelas).containsExactlyInAnyOrder("usuario", "conta", "transacao", "lancamento");
	}

	@Test
	void recusaSaldoNegativo() {
		long contaId = criarConta("00000000001", "0001");

		assertThatThrownBy(() -> jdbc.update("UPDATE conta SET saldo = -0.01 WHERE id = ?", contaId))
				.isInstanceOf(DataAccessException.class);
	}

	@Test
	void recusaTransacaoComValorZero() {
		long contaId = criarConta("00000000001", "0001");

		assertThatThrownBy(() -> inserirTransacao("DEPOSITO", "0.00", null, contaId, "chave-1"))
				.isInstanceOf(DataAccessException.class);
	}

	@Test
	void recusaDepositoComContaDeOrigem() {
		long origem = criarConta("00000000001", "0001");
		long destino = criarConta("00000000002", "0002");

		assertThatThrownBy(() -> inserirTransacao("DEPOSITO", "10.00", origem, destino, "chave-1"))
				.isInstanceOf(DataAccessException.class);
	}

	@Test
	void recusaTransferenciaParaAMesmaConta() {
		long conta = criarConta("00000000001", "0001");

		assertThatThrownBy(() -> inserirTransacao("TRANSFERENCIA", "10.00", conta, conta, "chave-1"))
				.isInstanceOf(DataAccessException.class);
	}

	@Test
	void recusaChaveDeIdempotenciaRepetida() {
		long conta = criarConta("00000000001", "0001");
		inserirTransacao("DEPOSITO", "10.00", null, conta, "chave-1");

		assertThatThrownBy(() -> inserirTransacao("DEPOSITO", "10.00", null, conta, "chave-1"))
				.isInstanceOf(DataAccessException.class);
	}

	@Test
	void recusaTelefoneECepForaDoFormato() {
		criarConta("00000000001", "0001");
		long usuarioId = jdbc.queryForObject("SELECT id FROM usuario WHERE cpf = '00000000001'", Long.class);

		assertThatThrownBy(() -> jdbc.update("UPDATE usuario SET telefone = '(31) 9999' WHERE id = ?", usuarioId))
				.isInstanceOf(DataAccessException.class);
		assertThatThrownBy(() -> jdbc.update("""
				INSERT INTO endereco (usuario_id, cep, logradouro, numero, bairro, cidade, uf)
				VALUES (?, '30535-90', 'Rua A', '1', 'Centro', 'Belo Horizonte', 'MG')""", usuarioId))
				.isInstanceOf(DataAccessException.class);
	}

	@Test
	void estornoPrecisaApontarParaATransferenciaEUmaVezSo() {
		long origem = criarConta("00000000001", "0001");
		long destino = criarConta("00000000002", "0002");
		inserirTransacao("TRANSFERENCIA", "10.00", origem, destino, "chave-1");
		long original = ultimoId();

		assertThatThrownBy(() -> inserirTransacao("ESTORNO", "10.00", destino, origem, "chave-2"))
				.isInstanceOf(DataAccessException.class); // sem estorno_de
		jdbc.update("""
				INSERT INTO transacao (tipo, valor, conta_origem_id, conta_destino_id, data_hora, chave_idempotencia, estorno_de)
				VALUES ('ESTORNO', 10.00, ?, ?, UTC_TIMESTAMP(6), 'chave-3', ?)""", destino, origem, original);
		assertThatThrownBy(() -> jdbc.update("""
				INSERT INTO transacao (tipo, valor, conta_origem_id, conta_destino_id, data_hora, chave_idempotencia, estorno_de)
				VALUES ('ESTORNO', 10.00, ?, ?, UTC_TIMESTAMP(6), 'chave-4', ?)""", destino, origem, original))
				.isInstanceOf(DataAccessException.class); // a mesma transferência duas vezes
	}

	private long criarConta(String cpf, String numero) {
		jdbc.update("""
				INSERT INTO usuario (nome, cpf, email, senha_hash, criado_em)
				VALUES ('Teste', ?, ?, 'hash', UTC_TIMESTAMP(6))
				""", cpf, cpf + "@teste.com");
		long usuarioId = ultimoId();

		jdbc.update("INSERT INTO conta (usuario_id, numero) VALUES (?, ?)", usuarioId, numero);
		return ultimoId();
	}

	private void inserirTransacao(String tipo, String valor, Long origem, long destino, String chave) {
		jdbc.update("""
				INSERT INTO transacao (tipo, valor, conta_origem_id, conta_destino_id, data_hora, chave_idempotencia)
				VALUES (?, ?, ?, ?, UTC_TIMESTAMP(6), ?)
				""", tipo, new BigDecimal(valor), origem, destino, chave);
	}

	// Funciona porque o teste é @Transactional: todos os comandos usam a mesma conexão.
	private long ultimoId() {
		return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
	}

}
