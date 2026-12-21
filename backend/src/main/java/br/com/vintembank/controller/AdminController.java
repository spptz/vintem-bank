package br.com.vintembank.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.AcoesAdminResponse;
import br.com.vintembank.dto.AdminContaDetalheResponse;
import br.com.vintembank.dto.AdminContaResponse;
import br.com.vintembank.dto.AdminContasResponse;
import br.com.vintembank.dto.Comprovante;
import br.com.vintembank.dto.ComprovanteTransferenciaResponse;
import br.com.vintembank.dto.ExtratoResponse;
import br.com.vintembank.dto.MotivoRequest;
import br.com.vintembank.entity.Categoria;
import br.com.vintembank.service.AdminService;
import br.com.vintembank.service.EstornoService;
import br.com.vintembank.service.ResultadoIdempotente;
import br.com.vintembank.util.ChaveIdempotencia;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Só para administradores (veja SomenteAdminInterceptor). Para os outros, todas estas rotas dão 404. */
@RestController
@RequestMapping("/admin")
@Tag(name = "Administração", description = "Só para administradores; para os demais, 404")
public class AdminController {

	private final AdminService adminService;
	private final EstornoService estornoService;

	public AdminController(AdminService adminService, EstornoService estornoService) {
		this.adminService = adminService;
		this.estornoService = estornoService;
	}

	@GetMapping("/contas")
	@Operation(summary = "Procura contas por parte do nome, e-mail, CPF ou número da conta, de 20 em 20")
	public AdminContasResponse buscar(@RequestParam(defaultValue = "") String busca,
			@RequestParam(defaultValue = "1") int pagina) {
		return adminService.buscar(busca, pagina);
	}

	@GetMapping("/contas/{numero}")
	@Operation(summary = "Uma conta e os últimos bloqueios, desbloqueios e estornos dela")
	public AdminContaDetalheResponse conta(@PathVariable String numero) {
		return adminService.conta(numero);
	}

	@GetMapping("/contas/{numero}/extrato")
	@Operation(summary = "O extrato de uma conta. Cada consulta fica registrada")
	public ExtratoResponse extrato(@UsuarioLogado Long adminId, @PathVariable String numero,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
			@RequestParam(required = false) Categoria categoria,
			@RequestParam(defaultValue = "1") int pagina) {
		return adminService.extrato(adminId, numero, inicio, fim, categoria, pagina);
	}

	@PostMapping("/contas/{numero}/bloqueio")
	@Operation(summary = "Bloqueia a conta: ela entra e consulta, mas não movimenta dinheiro. O dono é avisado")
	public AdminContaResponse bloquear(@UsuarioLogado Long adminId, @PathVariable String numero,
			@Valid @RequestBody MotivoRequest pedido) {
		return adminService.bloquear(adminId, numero, pedido.motivo());
	}

	@DeleteMapping("/contas/{numero}/bloqueio")
	@Operation(summary = "Desbloqueia a conta. O dono é avisado")
	public AdminContaResponse desbloquear(@UsuarioLogado Long adminId, @PathVariable String numero,
			@Valid @RequestBody MotivoRequest pedido) {
		return adminService.desbloquear(adminId, numero, pedido.motivo());
	}

	@GetMapping("/transacoes/{id}")
	@Operation(summary = "O comprovante de qualquer transação, com o estorno, se houver. Fica registrado")
	public Comprovante comprovante(@UsuarioLogado Long adminId, @PathVariable Long id) {
		return adminService.comprovante(adminId, id);
	}

	@PostMapping("/transacoes/{id}/estorno")
	@Operation(
			summary = "Estorna uma transferência: o valor volta para quem enviou, numa transação nova",
			description = "Uma vez por transferência (409 na segunda). 422 se quem recebeu não tiver o valor inteiro, "
					+ "com quanto falta. Funciona mesmo com a conta de quem recebeu bloqueada. Os dois são avisados.")
	public ResponseEntity<ComprovanteTransferenciaResponse> estornar(@UsuarioLogado Long adminId,
			@PathVariable Long id,
			@Parameter(in = ParameterIn.HEADER, required = true, description = "Chave única desta operação")
			@RequestHeader(name = ChaveIdempotencia.CABECALHO, required = false) String chaveIdempotencia,
			@Valid @RequestBody MotivoRequest pedido) {
		ResultadoIdempotente<ComprovanteTransferenciaResponse> resultado = estornoService.estornar(adminId, id,
				pedido.motivo(), ChaveIdempotencia.validar(chaveIdempotencia));
		return ResponseEntity.status(HttpStatus.CREATED)
				.header(ChaveIdempotencia.CABECALHO_REPETICAO, String.valueOf(resultado.repetido()))
				.body(resultado.comprovante());
	}

	@GetMapping("/acoes")
	@Operation(summary = "O registro de tudo o que os administradores fizeram, do mais recente para o mais antigo")
	public AcoesAdminResponse acoes(@RequestParam(defaultValue = "1") int pagina) {
		return adminService.acoes(pagina);
	}

}
