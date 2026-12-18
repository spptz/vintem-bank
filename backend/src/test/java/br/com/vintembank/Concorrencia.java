package br.com.vintembank;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Ajuda os testes a simular várias requisições chegando ao mesmo tempo. */
public final class Concorrencia {

	private Concorrencia() {
	}

	@FunctionalInterface
	public interface Tarefa<T> {
		T executar(int indice) throws Exception;
	}

	/**
	 * Cria uma thread por tarefa, deixa todas esperando numa "linha de largada" (CountDownLatch)
	 * e solta todas juntas. Devolve os resultados na ordem das tarefas.
	 */
	public static <T> List<T> dispararAoMesmoTempo(int quantidade, Tarefa<T> tarefa) throws Exception {
		CountDownLatch largada = new CountDownLatch(1);
		try (ExecutorService threads = Executors.newFixedThreadPool(quantidade)) {
			List<Future<T>> futuros = new ArrayList<>();
			for (int i = 0; i < quantidade; i++) {
				int indice = i;
				futuros.add(threads.submit(() -> {
					largada.await();
					return tarefa.executar(indice);
				}));
			}
			largada.countDown();

			List<T> resultados = new ArrayList<>();
			for (Future<T> futuro : futuros) {
				resultados.add(futuro.get());
			}
			return resultados;
		}
	}

}
