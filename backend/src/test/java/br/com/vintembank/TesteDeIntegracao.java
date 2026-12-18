package br.com.vintembank;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Junta tudo o que um teste de integração precisa:
 * - sobe a aplicação inteira (@SpringBootTest), com o MockMvc para simular requisições HTTP;
 * - usa um MySQL descartável no Docker (TestcontainersConfiguration);
 * - ativa o perfil "test" (src/test/resources/application-test.yml);
 * - pula o teste, em vez de falhar, se o Docker não estiver rodando.
 *
 * Como todas as classes usam a mesma configuração, o Spring reaproveita o mesmo contexto e o mesmo
 * container entre elas, e os testes ficam bem mais rápidos.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
public @interface TesteDeIntegracao {
}
