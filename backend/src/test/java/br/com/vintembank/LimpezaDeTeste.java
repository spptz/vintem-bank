package br.com.vintembank;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Testes de concorrência não podem ser @Transactional (cada requisição precisa da sua própria
 * transação, como em produção), então o que eles criam fica no banco. Esta classe apaga tudo
 * de um usuário de teste, na ordem que as chaves estrangeiras exigem.
 *
 * É a única exceção à regra "transações e lançamentos nunca são apagados": vale só para os testes.
 */
public final class LimpezaDeTeste {

	private LimpezaDeTeste() {
	}

	public static void apagarUsuario(JdbcTemplate jdbc, String email) {
		jdbc.update("""
				DELETE l FROM lancamento l
				JOIN conta c ON c.id = l.conta_id
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email = ?""", email);
		jdbc.update("""
				DELETE t FROM transacao t
				JOIN conta c ON c.id = t.conta_destino_id
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email = ?""", email);
		jdbc.update("DELETE c FROM conta c JOIN usuario u ON u.id = c.usuario_id WHERE u.email = ?", email);
		jdbc.update("DELETE FROM usuario WHERE email = ?", email);
	}

}
