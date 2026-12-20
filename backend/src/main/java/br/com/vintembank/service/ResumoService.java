package br.com.vintembank.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vintembank.config.VintemProperties;
import br.com.vintembank.dto.ResumoResponse;
import br.com.vintembank.dto.ResumoResponse.Anterior;
import br.com.vintembank.dto.ResumoResponse.Destino;
import br.com.vintembank.dto.ResumoResponse.Destinos;
import br.com.vintembank.dto.ResumoResponse.Mes;
import br.com.vintembank.dto.ResumoResponse.Outros;
import br.com.vintembank.dto.ResumoResponse.PorCategoria;
import br.com.vintembank.dto.ResumoResponse.Saldo;
import br.com.vintembank.entity.Categoria;
import br.com.vintembank.entity.TipoLancamento;
import br.com.vintembank.repository.ContaRepository;
import br.com.vintembank.repository.ResumoRepository;
import br.com.vintembank.repository.ResumoRepository.Total;
import br.com.vintembank.repository.ResumoRepository.TotalEnviado;
import br.com.vintembank.service.PeriodoDoResumo.Trecho;

/** Quanto entrou, quanto saiu, com o quê e para quem, num mês ou num ano. */
@Service
public class ResumoService {

	private static final int MAIORES = 5;
	private static final BigDecimal ZERO = new BigDecimal("0.00");

	private final ContaRepository contas;
	private final ResumoRepository resumos;
	private final ZoneId fuso;
	private final Clock relogio;

	public ResumoService(ContaRepository contas, ResumoRepository resumos, VintemProperties geral, Clock relogio) {
		this.contas = contas;
		this.resumos = resumos;
		this.fuso = geral.fusoHorario();
		this.relogio = relogio;
	}

	/**
	 * @Transactional: todas as consultas enxergam o banco como ele estava na primeira (REPEATABLE READ, o
	 * padrão do MySQL). Um Pix que saia no meio não faz as categorias somarem mais do que o total.
	 *
	 * @param mes null se pediu um ano; sem os dois, vale o mês atual
	 */
	@Transactional(readOnly = true)
	public ResumoResponse consultar(Long usuarioId, YearMonth mes, Integer ano) {
		LocalDate hoje = LocalDate.ofInstant(relogio.instant(), fuso);
		PeriodoDoResumo periodo = PeriodoDoResumo.resolver(mes, ano, hoje);
		Long contaId = contas.idPorUsuario(usuarioId)
				.orElseThrow(() -> new IllegalStateException("Usuário " + usuarioId + " sem conta."));
		LocalDate primeiroMovimento = resumos.primeiroMovimento(contaId).map(i -> LocalDate.ofInstant(i, fuso))
				.orElse(hoje);

		// Uma consulta só: o período, o anterior e cada mês do gráfico.
		List<YearMonth> meses = periodo.mesesDoGrafico(YearMonth.from(primeiroMovimento));
		List<Trecho> trechos = new ArrayList<>(List.of(periodo.inteiro(), periodo.anterior()));
		meses.forEach(m -> trechos.add(Trecho.de(m)));
		List<Total> totais = resumos.totais(contaId, emJson(trechos));

		Anterior anterior = periodo.anterior().fim().isBefore(primeiroMovimento) ? null
				: new Anterior(entrou(totais, 1), saiu(totais, 1));
		List<Mes> porMes = IntStream.range(0, meses.size())
				.mapToObj(i -> new Mes(meses.get(i), entrou(totais, i + 2), saiu(totais, i + 2))).toList();

		Instant inicio = comecoDe(periodo.inteiro().inicio());
		Instant fim = comecoDe(periodo.inteiro().fim().plusDays(1));
		return new ResumoResponse(periodo.inteiro().inicio(), periodo.inteiro().fim(),
				YearMonth.from(primeiroMovimento), entrou(totais, 0), saiu(totais, 0), anterior, porMes,
				porCategoria(contaId, inicio, fim), destinos(contaId, inicio, fim),
				saldos(contaId, periodo.pontosDoSaldo(primeiroMovimento)));
	}

	private List<PorCategoria> porCategoria(Long contaId, Instant inicio, Instant fim) {
		// Quem não escolheu e quem escolheu "Outros" são a mesma fatia.
		Map<Categoria, PorCategoria> somas = resumos.porCategoria(contaId, inicio, fim).stream()
				.map(t -> new PorCategoria(Objects.requireNonNullElse(t.categoria(), Categoria.OUTROS), t.total(),
						t.quantidade()))
				.collect(Collectors.toMap(PorCategoria::categoria, c -> c, (a, b) -> new PorCategoria(a.categoria(),
						a.total().add(b.total()), a.quantidade() + b.quantidade())));
		return somas.values().stream()
				.sorted(Comparator.comparing(PorCategoria::total).reversed().thenComparing(PorCategoria::categoria))
				.toList();
	}

	private Destinos destinos(Long contaId, Instant inicio, Instant fim) {
		List<Destino> maiores = resumos.maioresDestinos(contaId, inicio, fim, PageRequest.of(0, MAIORES)).stream()
				.map(d -> new Destino(d.nome(), d.conta(), d.total(), d.quantidade()))
				.toList();
		// "Outros" é o total menos os maiores: assim a soma da tela sempre bate com o que saiu.
		TotalEnviado todos = resumos.totalEnviado(contaId, inicio, fim);
		long pessoas = todos.pessoas() - maiores.size();
		Outros outros = pessoas <= 0 ? null : new Outros(pessoas,
				todos.total().subtract(maiores.stream().map(Destino::total).reduce(ZERO, BigDecimal::add)),
				todos.quantidade() - maiores.stream().mapToLong(Destino::quantidade).sum());
		return new Destinos(maiores, outros);
	}

	private List<Saldo> saldos(Long contaId, List<Trecho> pontos) {
		List<BigDecimal> valores = resumos.saldosNoFim(contaId, emJson(pontos));
		return IntStream.range(0, pontos.size()).mapToObj(i -> new Saldo(pontos.get(i).fim(), valores.get(i)))
				.toList();
	}

	private static BigDecimal entrou(List<Total> totais, int indice) {
		return total(totais, indice, TipoLancamento.CREDITO);
	}

	private static BigDecimal saiu(List<Total> totais, int indice) {
		return total(totais, indice, TipoLancamento.DEBITO);
	}

	private static BigDecimal total(List<Total> totais, int indice, TipoLancamento tipo) {
		return totais.stream()
				.filter(t -> t.getPosicao() == indice + 1 && t.getTipo().equals(tipo.name()))
				.map(Total::getTotal).findFirst().orElse(ZERO);
	}

	/** Cada trecho como [início, fim), em UTC. Só há datas aqui, nada que precise de escape. */
	private String emJson(List<Trecho> trechos) {
		return trechos.stream()
				.map(t -> "{\"inicio\":\"%s\",\"fim\":\"%s\"}".formatted(emUtc(t.inicio()), emUtc(t.fim().plusDays(1))))
				.collect(Collectors.joining(",", "[", "]"));
	}

	private LocalDateTime emUtc(LocalDate dia) {
		return LocalDateTime.ofInstant(comecoDe(dia), ZoneOffset.UTC);
	}

	/** 00:00 do dia em Brasília. */
	private Instant comecoDe(LocalDate dia) {
		return dia.atStartOfDay(fuso).toInstant();
	}

}
