package br.com.vintembank.controller;

import java.time.YearMonth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.ResumoResponse;
import br.com.vintembank.service.ResumoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Resumo", description = "Quanto entrou, quanto saiu, com o quê e para quem")
public class ResumoController {

	private final ResumoService resumoService;

	public ResumoController(ResumoService resumoService) {
		this.resumoService = resumoService;
	}

	@GetMapping("/resumo")
	@Operation(
			summary = "Os números e os gráficos de um mês ou de um ano",
			description = "Informe o mês ou o ano; sem nenhum dos dois, vale o mês atual. Horário de Brasília.")
	public ResumoResponse consultar(
			@UsuarioLogado Long usuarioId,
			@Parameter(schema = @Schema(type = "string", example = "2026-12"))
			@RequestParam(required = false) YearMonth mes,
			@Parameter(example = "2026")
			@RequestParam(required = false) Integer ano) {
		return resumoService.consultar(usuarioId, mes, ano);
	}

}
