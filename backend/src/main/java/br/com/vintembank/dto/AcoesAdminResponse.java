package br.com.vintembank.dto;

import java.util.List;

public record AcoesAdminResponse(List<AcaoAdminResponse> itens, int pagina, int totalPaginas) {
}
