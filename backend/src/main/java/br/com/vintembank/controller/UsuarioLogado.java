package br.com.vintembank.controller;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import io.swagger.v3.oas.annotations.Parameter;

/**
 * Injeta o id do usuário logado, tirado do campo "sub" do token JWT já validado.
 *
 * Uso: public ContaResponse consultar(@UsuarioLogado Long usuarioId)
 *
 * É por aqui que a API sabe de quem é a conta: nunca por um id vindo da URL ou do corpo da requisição.
 * Assim, um usuário não tem como pedir os dados (ou o dinheiro) de outro.
 *
 * Por baixo, é o @AuthenticationPrincipal do Spring Security: o "principal" de uma requisição com JWT
 * é o próprio token (classe Jwt), e a expressão lê o subject dele e converte para Long.
 * O @Parameter(hidden = true) esconde este parâmetro do Swagger, porque ele não vem do cliente.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal(expression = "T(java.lang.Long).valueOf(subject)")
@Parameter(hidden = true)
public @interface UsuarioLogado {
}
