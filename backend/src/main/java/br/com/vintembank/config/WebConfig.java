package br.com.vintembank.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import br.com.vintembank.controller.LimitePorOrigemInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final LimitePorOrigemInterceptor limitePorOrigem;

	public WebConfig(LimitePorOrigemInterceptor limitePorOrigem) {
		this.limitePorOrigem = limitePorOrigem;
	}

	@Override
	public void addInterceptors(InterceptorRegistry interceptors) {
		interceptors.addInterceptor(limitePorOrigem).addPathPatterns("/auth/login", "/auth/cadastro");
	}

}
