package br.com.vintembank.dto;

import java.util.List;

public record AdminContasResponse(List<AdminContaResponse> itens, int pagina, int totalPaginas, long total) {
}
