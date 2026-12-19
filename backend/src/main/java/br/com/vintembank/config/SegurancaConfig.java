package br.com.vintembank.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SegurancaConfig {

	private static final String[] ROTAS_DO_SWAGGER = { "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**" };

	@Bean
	SecurityFilterChain filtroDeSeguranca(HttpSecurity http, RespostasDeSeguranca respostas) throws Exception {
		http
				// CSRF protege sessões baseadas em cookie. Aqui o token vai no cabeçalho Authorization,
				// que o navegador não envia sozinho, então o ataque de CSRF não se aplica.
				.csrf(AbstractHttpConfigurer::disable)
				// Sem sessão no servidor: cada requisição se identifica pelo próprio token.
				.sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(rotas -> rotas
						.requestMatchers(HttpMethod.POST, "/auth/cadastro", "/auth/login", "/auth/refresh", "/auth/logout").permitAll()
						.requestMatchers(ROTAS_DO_SWAGGER).permitAll()
						.requestMatchers("/error").permitAll()
						// Só diz se a API está de pé. É o que o Docker consulta; o Caddy não a expõe para fora.
						.requestMatchers("/actuator/health").permitAll()
						.anyRequest().authenticated())
				// Lê o "Authorization: Bearer <token>" de cada requisição e valida assinatura e validade.
				.oauth2ResourceServer(servidor -> servidor
						.jwt(Customizer.withDefaults())
						.authenticationEntryPoint(respostas)
						.accessDeniedHandler(respostas))
				.exceptionHandling(excecoes -> excecoes
						.authenticationEntryPoint(respostas)
						.accessDeniedHandler(respostas));
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provedor = new DaoAuthenticationProvider(usuarios);
		provedor.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provedor);
	}

	@Bean
	JwtEncoder jwtEncoder(JwtProperties propriedades) {
		return NimbusJwtEncoder.withSecretKey(chave(propriedades)).algorithm(MacAlgorithm.HS256).build();
	}

	@Bean
	JwtDecoder jwtDecoder(JwtProperties propriedades) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chave(propriedades))
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		// Além da assinatura e da data de expiração, confere se o token foi emitido por esta API.
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(propriedades.emissor()));
		return decoder;
	}

	private static SecretKey chave(JwtProperties propriedades) {
		return new SecretKeySpec(propriedades.segredo().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

}
