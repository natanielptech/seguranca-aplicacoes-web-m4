package br.com.curso.testes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Laboratório de testes de segurança (módulo 4).
 *
 * <p>ATENÇÃO: as rotas /vulneravel/** são <b>propositalmente vulneráveis</b>. Execute somente
 * localmente, para estudo. Nunca publique em rede/Internet.
 */
@SpringBootApplication
public class TestesLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(TestesLabApplication.class, args);
    }
}
