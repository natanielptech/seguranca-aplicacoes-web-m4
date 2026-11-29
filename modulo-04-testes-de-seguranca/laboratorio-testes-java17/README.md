# laboratorio-testes-java17

Laboratório do Módulo 4: aplicação Spring Boot com uma API **vulnerável** (`/vulneravel/**`) e uma **segura** (`/seguro/**`) para praticar **testes de segurança com proxy** (ZAP/Burp), mais um painel que repete os testes A a J do material.

- Java 17 · Spring Boot 4.2 · Spring JDBC · H2 em memória
- ⚠️ Contém código propositalmente inseguro. Rode apenas localmente.

```bash
mvn spring-boot:run   # http://localhost:8080
mvn test              # 30 testes: o mesmo teste acha a falha na vulnerável e é barrado na segura
```

- **Painel de testes:** http://localhost:8080 (bateria A–J, headers, cookies, relatório)
- **Loja (alvo do proxy):** http://localhost:8080/loja.html
- **Banco H2:** http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:laboratorio-testes`, user `sa`, senha vazia)

> A aplicação usa a porta **8080**, a mesma padrão do ZAP/Burp. Configure o proxy em outra porta (por exemplo, 8090), ou suba a aplicação com `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=18080`.

Guia completo: [`../08-laboratorio-java-testes.md`](../08-laboratorio-java-testes.md).
