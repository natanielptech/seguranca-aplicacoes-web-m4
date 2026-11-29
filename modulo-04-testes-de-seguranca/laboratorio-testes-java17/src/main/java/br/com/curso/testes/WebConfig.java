package br.com.curso.testes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // ❌ Versão vulnerável: VAZA tecnologia/versão (valores SIMULADOS, para a aula) e não envia
        //    nenhum header de segurança.
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                res.setHeader("Server", "Apache/2.4.29 (Ubuntu)");
                res.setHeader("X-Powered-By", "PHP/5.6.40");
                return true;
            }
        }).addPathPatterns("/vulneravel/**");

        // ✅ Versão segura: headers de segurança e nenhuma informação de tecnologia.
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                res.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
                res.setHeader("X-Content-Type-Options", "nosniff");
                res.setHeader("X-Frame-Options", "DENY");
                res.setHeader("Referrer-Policy", "no-referrer");
                res.setHeader("Cache-Control", "no-store");
                // Só tem efeito sobre HTTPS; em HTTP local o navegador ignora.
                res.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
                return true;
            }
        }).addPathPatterns("/seguro/**");
    }
}
