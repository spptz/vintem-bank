package br.com.vintembank.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.vintembank.dto.ExtratoResponse;
import br.com.vintembank.entity.Categoria;
import br.com.vintembank.service.ExtratoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Extrato")
public class ExtratoController {

	private final ExtratoService extratoService;

	public ExtratoController(ExtratoService extratoService) {
		this.extratoService = extratoService;
	}

	@GetMapping("/extrato")
	@Operation(
			summary = "Lançamentos da conta do usuário logado, do mais recente para o mais antigo",
			description = "Datas no horário de Brasília, as duas incluídas. Sem datas, mostra os últimos 30 dias. "
					+ "Período máximo de 1 ano por consulta.")
	public ExtratoResponse consultar(
			@UsuarioLogado Long usuarioId,
			@Parameter(description = "Primeiro dia (AAAA-MM-DD). Padrão: 29 dias antes do fim", example = "2026-12-01")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
			@Parameter(description = "Último dia (AAAA-MM-DD). Padrão: hoje", example = "2026-12-18")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
			@Parameter(description = "Só o que saiu nesta categoria. Padrão: tudo")
			@RequestParam(required = false) Categoria categoria,
			@Parameter(description = "Página, a partir de 1")
			@RequestParam(defaultValue = "1") int pagina,
			@Parameter(description = "Itens por página, de 1 a 100")
			@RequestParam(defaultValue = "20") int tamanho) {
		return extratoService.consultar(usuarioId, inicio, fim, categoria, pagina, tamanho);
	}

}
