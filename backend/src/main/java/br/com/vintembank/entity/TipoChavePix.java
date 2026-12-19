package br.com.vintembank.entity;

import java.util.regex.Pattern;

import br.com.vintembank.exception.RequisicaoInvalidaException;
import br.com.vintembank.util.Normalizacao;

/** Os quatro tipos de chave Pix, cada um com o seu jeito de escrever o mesmo valor sempre igual. */
public enum TipoChavePix {

	CPF("\\d{11}", "CPF inválido.") {
		@Override
		String limpar(String digitado) {
			return Normalizacao.somenteDigitos(digitado);
		}
	},
	EMAIL("[^\\s@]+@[^\\s@]+\\.[^\\s@]+", "E-mail inválido.") {
		@Override
		String limpar(String digitado) {
			return Normalizacao.email(digitado);
		}
	},
	TELEFONE("\\d{10,11}", "Telefone inválido. Informe o DDD e o número.") {
		@Override
		String limpar(String digitado) {
			return Normalizacao.somenteDigitos(digitado);
		}
	},
	ALEATORIA("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}", "Chave aleatória inválida. Confira se copiou inteira.") {
		@Override
		String limpar(String digitado) {
			return Normalizacao.email(digitado); // sem espaços nas pontas e em minúsculas
		}
	};

	private final Pattern formato;
	private final String mensagem;

	TipoChavePix(String formato, String mensagem) {
		this.formato = Pattern.compile(formato);
		this.mensagem = mensagem;
	}

	abstract String limpar(String digitado);

	/** "529.982.247-25" e "52998224725" viram a mesma chave. Lança RequisicaoInvalidaException se não servir. */
	public String normalizar(String digitado) {
		String valor = limpar(digitado);
		if (!formato.matcher(valor).matches()) {
			throw new RequisicaoInvalidaException(mensagem);
		}
		return valor;
	}

}
