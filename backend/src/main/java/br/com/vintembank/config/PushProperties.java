package br.com.vintembank.config;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/**
 * Configuração do Web Push ("vintem.push.*").
 *
 * @param chavePublica  VAPID, em base64url. Sem as duas chaves, o push fica desligado e o resto funciona.
 * @param chavePrivada  VAPID, em base64url. Segredo: vem do ambiente, nunca do repositório.
 * @param contato       Para os serviços de push saberem a quem reclamar: uma URL https ou "mailto:".
 * @param servicos      Para quem o servidor aceita enviar. O endereço vem do navegador; sem esta lista, alguém
 *                      poderia cadastrar um endereço qualquer e usar o servidor para fazer chamadas por ele.
 * @param exigirHttps   Desligado só nos testes, que usam um serviço de push falso em http://localhost.
 * @param proxy         "host:porta" do proxy de saída; vazio para sair direto. Em produção, a API não tem
 *                      internet e só alcança os serviços de push por ele.
 */
@Validated
@ConfigurationProperties(prefix = "vintem.push")
public record PushProperties(
		String chavePublica,
		String chavePrivada,
		@NotBlank String contato,
		@NotEmpty List<String> servicos,
		boolean exigirHttps,
		String proxy) {

	public boolean ativo() {
		return chavePublica != null && !chavePublica.isBlank() && chavePrivada != null && !chavePrivada.isBlank();
	}

	/** O proxy de saída, se houver. */
	public Optional<InetSocketAddress> enderecoDoProxy() {
		if (proxy == null || proxy.isBlank()) {
			return Optional.empty();
		}
		int doisPontos = proxy.lastIndexOf(':');
		return Optional.of(InetSocketAddress.createUnresolved(proxy.substring(0, doisPontos).strip(),
				Integer.parseInt(proxy.substring(doisPontos + 1).strip())));
	}

	/** O endereço é de um serviço de push conhecido? "web.push.apple.com" vale por "push.apple.com". */
	public boolean permite(URI endereco) {
		String esquema = endereco.getScheme();
		String host = endereco.getHost();
		if (host == null || endereco.getRawUserInfo() != null
				|| !("https".equals(esquema) || !exigirHttps && "http".equals(esquema))) {
			return false;
		}
		String nome = host.toLowerCase(Locale.ROOT);
		return servicos.stream().anyMatch(servico -> nome.equals(servico) || nome.endsWith("." + servico));
	}

}
