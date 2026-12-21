package br.com.vintembank;

import java.util.Collections;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Testes de concorrência não podem ser @Transactional (cada requisição precisa da sua própria
 * transação, como em produção), então o que eles criam fica no banco. Esta classe apaga tudo
 * de usuários de teste, na ordem que as chaves estrangeiras exigem:
 * lançamentos → transações → contas → usuários.
 *
 * É a única exceção à regra "transações e lançamentos nunca são apagados": vale só para os testes.
 */
public final class LimpezaDeTeste {

	private LimpezaDeTeste() {
	}

	public static void apagarUsuario(JdbcTemplate jdbc, String email) {
		apagarUsuarios(jdbc, email);
	}

	/** Apaga juntos usuários que trocaram transferências entre si. */
	public static void apagarUsuarios(JdbcTemplate jdbc, String... emails) {
		String marcadores = String.join(", ", Collections.nCopies(emails.length, "?"));
		Object[] parametros = emails;

		jdbc.update("DELETE f FROM foto_perfil f JOIN usuario u ON u.id = f.usuario_id WHERE u.email IN (%s)"
				.formatted(marcadores), parametros);
		jdbc.update("DELETE e FROM endereco e JOIN usuario u ON u.id = e.usuario_id WHERE u.email IN (%s)"
				.formatted(marcadores), parametros);
		jdbc.update("DELETE r FROM refresh_token r JOIN usuario u ON u.id = r.usuario_id WHERE u.email IN (%s)"
				.formatted(marcadores), parametros);
		jdbc.update("""
				DELETE i FROM inscricao_push i
				JOIN conta c ON c.id = i.conta_id
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (%s)""".formatted(marcadores), parametros);
		jdbc.update("""
				DELETE n FROM notificacao n
				JOIN conta c ON c.id = n.conta_id
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (%s)""".formatted(marcadores), parametros);
		jdbc.update("""
				DELETE a FROM acao_admin a
				JOIN conta c ON c.id = a.conta_id
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (%s)""".formatted(marcadores), parametros);
		jdbc.update("""
				DELETE l FROM lancamento l
				JOIN transacao t ON t.id = l.transacao_id
				JOIN conta c ON c.id IN (t.conta_origem_id, t.conta_destino_id)
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (%s)""".formatted(marcadores), parametros);
		jdbc.update("""
				DELETE g FROM categoria_transferencia g
				JOIN transacao t ON t.id = g.transacao_id
				JOIN conta c ON c.id IN (t.conta_origem_id, t.conta_destino_id)
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (%s)""".formatted(marcadores), parametros);
		// Os estornos primeiro: eles apontam para a transferência original.
		jdbc.update("""
				DELETE t FROM transacao t
				JOIN conta c ON c.id IN (t.conta_origem_id, t.conta_destino_id)
				JOIN usuario u ON u.id = c.usuario_id
				WHERE t.estorno_de IS NOT NULL AND u.email IN (%s)""".formatted(marcadores), parametros);
		jdbc.update("""
				DELETE t FROM transacao t
				JOIN conta c ON c.id IN (t.conta_origem_id, t.conta_destino_id)
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (%s)""".formatted(marcadores), parametros);
		jdbc.update("""
				DELETE k FROM contato k
				JOIN conta c ON c.id IN (k.conta_id, k.conta_contato_id)
				JOIN usuario u ON u.id = c.usuario_id
				WHERE u.email IN (%s)""".formatted(marcadores), parametros);
		jdbc.update("DELETE p FROM chave_pix p JOIN conta c ON c.id = p.conta_id JOIN usuario u ON u.id = c.usuario_id WHERE u.email IN (%s)"
				.formatted(marcadores), parametros);
		jdbc.update("DELETE c FROM conta c JOIN usuario u ON u.id = c.usuario_id WHERE u.email IN (%s)"
				.formatted(marcadores), parametros);
		jdbc.update("DELETE FROM usuario WHERE email IN (%s)".formatted(marcadores), parametros);
	}

}
