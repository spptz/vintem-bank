package br.com.vintembank.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import br.com.vintembank.controller.LimitePorOrigemInterceptor;
import br.com.vintembank.controller.SomenteAdminInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final LimitePorOrigemInterceptor limitePorOrigem;
	private final SomenteAdminInterceptor somenteAdmin;

	public WebConfig(LimitePorOrigemInterceptor limitePorOrigem, SomenteAdminInterceptor somenteAdmin) {
		this.limitePorOrigem = limitePorOrigem;
		this.somenteAdmin = somenteAdmin;
	}

	@Override
	public void addInterceptors(InterceptorRegistry interceptors) {
		interceptors.addInterceptor(limitePorOrigem).addPathPatterns("/auth/login", "/auth/cadastro");
		interceptors.addInterceptor(somenteAdmin).addPathPatterns("/admin", "/admin/**");
	}

}
