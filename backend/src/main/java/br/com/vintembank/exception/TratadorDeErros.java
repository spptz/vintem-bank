package br.com.vintembank.exception;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import br.com.vintembank.controller.CookieDeSessao;

/**
 * Transforma exceções em respostas HTTP, todas no formato ProblemDetail (RFC 9457):
 * { "type", "title", "status", "detail", "instance" } e, em erros de validação, "campos".
 *
 * Herdamos de ResponseEntityExceptionHandler para que os erros que o próprio Spring MVC lança
 * (rota inexistente, método HTTP errado etc.) também saiam nesse formato.
 */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

	private final CookieDeSessao cookieDeSessao;

	public TratadorDeErros(CookieDeSessao cookieDeSessao) {
		this.cookieDeSessao = cookieDeSessao;
	}

	public record CampoInvalido(String campo, String mensagem) {
	}

	// ---------- 400: dados de entrada ----------

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
				.map(erro -> new CampoInvalido(erro.getField(), erro.getDefaultMessage()))
				.toList();

		ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
				"Um ou mais campos estão inválidos. Confira a lista em \"campos\".");
		problema.setProperty("campos", campos);
		return ResponseEntity.badRequest().body(problema);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido",
				"O JSON enviado está malformado ou tem algum campo com o tipo errado.");
		return ResponseEntity.badRequest().body(problema);
	}

	/** Parâmetro de URL com tipo errado: ?inicio=2026-13-40, ?pagina=abc, /transacoes/xyz. */
	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		String parametro = ex instanceof MethodArgumentTypeMismatchException doMetodo
				? doMetodo.getName()
				: ex.getPropertyName();
		String detalhe = ex.getRequiredType() == LocalDate.class
				? "Data inválida em '%s'. Use o formato AAAA-MM-DD.".formatted(parametro)
				: "Valor inválido em '%s'.".formatted(parametro);
		return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Parâmetro inválido", detalhe));
	}

	/** Arquivo maior que o limite de upload (application.yml). O servidor recusa sem guardá-lo na memória. */
	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
				.body(problema(HttpStatus.CONTENT_TOO_LARGE, "Arquivo grande demais", "O arquivo pode ter no máximo 2 MB."));
	}

	@ExceptionHandler(RequisicaoInvalidaException.class)
	ResponseEntity<ProblemDetail> requisicaoInvalida(RequisicaoInvalidaException ex) {
		return ResponseEntity.badRequest()
				.body(problema(HttpStatus.BAD_REQUEST, "Requisição inválida", ex.getMessage()));
	}

	// ---------- 404: não encontrado ----------

	@ExceptionHandler(RecursoNaoEncontradoException.class)
	ResponseEntity<ProblemDetail> naoEncontrado(RecursoNaoEncontradoException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(problema(HttpStatus.NOT_FOUND, "Não encontrado", ex.getMessage()));
	}

	// ---------- 422: regra de negócio ----------

	@ExceptionHandler(RegraDeNegocioException.class)
	ResponseEntity<ProblemDetail> regraDeNegocio(RegraDeNegocioException ex) {
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
				.body(problema(HttpStatus.UNPROCESSABLE_CONTENT, "Operação não permitida", ex.getMessage()));
	}

	/** O erro vem também em "campos", para o front mostrá-lo ao lado do campo da senha. */
	@ExceptionHandler(SenhaIncorretaException.class)
	ResponseEntity<ProblemDetail> senhaIncorreta(SenhaIncorretaException ex) {
		ProblemDetail problema = problema(HttpStatus.UNPROCESSABLE_CONTENT, "Senha incorreta", ex.getMessage());
		problema.setProperty("campos", List.of(new CampoInvalido(ex.getCampo(), ex.getMessage())));
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(problema);
	}

	// ---------- 401 e 403: autenticação e permissão ----------

	/** Sessão terminada: além do 401, manda apagar o cookie, para o navegador não ficar com um token inútil. */
	@ExceptionHandler(SessaoInvalidaException.class)
	ResponseEntity<ProblemDetail> sessaoInvalida(SessaoInvalidaException ex) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.header(HttpHeaders.SET_COOKIE, cookieDeSessao.apagar())
				.body(problema(HttpStatus.UNAUTHORIZED, "Sessão encerrada", ex.getMessage()));
	}

	@ExceptionHandler(RenovacaoConcorrenteException.class)
	ResponseEntity<ProblemDetail> renovacaoConcorrente(RenovacaoConcorrenteException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(problema(HttpStatus.CONFLICT, "Renovação simultânea", ex.getMessage()));
	}

	@ExceptionHandler(ContaEncerradaException.class)
	ResponseEntity<ProblemDetail> contaEncerrada(ContaEncerradaException ex) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(problema(HttpStatus.FORBIDDEN, "Conta encerrada", ex.getMessage()));
	}

	@ExceptionHandler(BadCredentialsException.class)
	ResponseEntity<ProblemDetail> credenciaisInvalidas(BadCredentialsException ex) {
		// A mesma mensagem para "usuário não existe" e "senha errada", para não revelar quem tem cadastro.
		ProblemDetail problema = problema(HttpStatus.UNAUTHORIZED, "Credenciais inválidas",
				"E-mail/CPF ou senha incorretos.");
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problema);
	}

	@ExceptionHandler(LoginBloqueadoException.class)
	ResponseEntity<ProblemDetail> loginBloqueado(LoginBloqueadoException ex) {
		long minutos = ex.minutosRestantes();
		ProblemDetail problema = problema(HttpStatus.TOO_MANY_REQUESTS, "Login bloqueado temporariamente",
				"Muitas tentativas de login sem sucesso. Por segurança, tente de novo em %d %s."
						.formatted(minutos, minutos == 1 ? "minuto" : "minutos"));
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
				// Diz ao cliente, em segundos, quando vale a pena tentar de novo.
				.header(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(ex.getTempoRestante().toSeconds(), 1)))
				.body(problema);
	}

	@ExceptionHandler(MuitasRequisicoesException.class)
	ResponseEntity<ProblemDetail> muitasRequisicoes(MuitasRequisicoesException ex) {
		long segundos = Math.max(ex.getEspera().toSeconds(), 1);
		long minutos = (segundos + 59) / 60; // para cima: faltando 30 segundos, diz "1 minuto"
		ProblemDetail problema = problema(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas",
				"%s. Tente de novo em %d %s.".formatted(ex.getMessage(), minutos, minutos == 1 ? "minuto" : "minutos"));
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
				.header(HttpHeaders.RETRY_AFTER, String.valueOf(segundos))
				.body(problema);
	}

	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<ProblemDetail> naoAutenticado(AuthenticationException ex) {
		boolean tokenInvalido = ex instanceof InvalidBearerTokenException;
		String detalhe = tokenInvalido
				? "O token é inválido ou expirou. Faça login novamente."
				: "É preciso fazer login para acessar este recurso.";

		ProblemDetail problema = problema(HttpStatus.UNAUTHORIZED, "Não autenticado", detalhe);
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				// Cabeçalho exigido pelo padrão do Bearer Token (RFC 6750).
				.header(HttpHeaders.WWW_AUTHENTICATE, tokenInvalido ? "Bearer error=\"invalid_token\"" : "Bearer")
				.body(problema);
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ProblemDetail> acessoNegado(AccessDeniedException ex) {
		ProblemDetail problema = problema(HttpStatus.FORBIDDEN, "Acesso negado",
				"Você não tem permissão para acessar este recurso.");
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problema);
	}

	// ---------- 409: conflitos ----------

	@ExceptionHandler(ConflitoException.class)
	ResponseEntity<ProblemDetail> conflito(ConflitoException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(problema(HttpStatus.CONFLICT, "Conflito", ex.getMessage()));
	}

	/** Quando duas requisições disputam o mesmo dado único (por exemplo, o mesmo CPF ao mesmo tempo). */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ProblemDetail> violacaoDeIntegridade(DataIntegrityViolationException ex) {
		log.warn("Violação de integridade no banco: {}", ex.getMostSpecificCause().getClass().getSimpleName());
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(problema(HttpStatus.CONFLICT, "Conflito",
						"Os dados enviados conflitam com um registro existente. Tente novamente."));
	}

	// ---------- 500: qualquer outra coisa ----------

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> erroInesperado(Exception ex) {
		// O detalhe técnico fica só no log do servidor. O cliente recebe uma mensagem genérica.
		log.error("Erro inesperado", ex);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
						"Algo deu errado do nosso lado. Tente novamente em instantes."));
	}

	private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
		problema.setTitle(titulo);
		return problema;
	}

}
