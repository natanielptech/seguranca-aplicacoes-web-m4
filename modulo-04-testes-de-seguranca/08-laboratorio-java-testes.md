# 8. Laboratório prático em Java + Spring Boot: testes de segurança na prática

> **Aviso:** os projetos [`laboratorio-testes/`](laboratorio-testes) e [`laboratorio-testes-java17/`](laboratorio-testes-java17) contêm uma API **propositalmente vulnerável**. Rode somente na sua máquina, nunca exponha em rede ou Internet, e nunca use essas técnicas em sistemas de terceiros sem autorização.

## 8.1 O que é o projeto

É o **alvo** dos testes deste módulo. Uma aplicação Spring Boot com **duas versões da mesma API**: a vulnerável tem as falhas que um teste de segurança encontra; a segura traz as correções. Você usa o **ZAP** ou o **Burp** para interceptar, alterar e reenviar requisições (tópicos 4 e 5) e compara os resultados.

Stack: **Java 25 (LTS)** ou **Java 17 (LTS)**, **Spring Boot 4.2**, **Spring JDBC (`JdbcClient`)** e **H2 em memória**. O conteúdo dos laboratórios é igual; escolha a pasta conforme o JDK instalado.

Endpoints (iguais nas duas versões, com prefixo `/vulneravel` ou `/seguro`):

| Método | Rota | Para que serve |
|---|---|---|
| `POST` | `/auth/login` | Login (JSON `{"username","password"}`) |
| `POST` | `/auth/logout` | Logout |
| `GET` | `/pedidos` | Meus pedidos |
| `GET` | `/pedidos/{id}` | Um pedido |
| `POST` | `/pedidos` | Criar pedido |
| `PUT` | `/perfil` | Atualizar perfil |
| `GET` | `/admin/usuarios` | Listar usuários (somente ADMIN) |
| `GET` | `/admin/config` | Configurações (somente ADMIN) |

Contas e dados de teste (senhas em texto puro **apenas porque é laboratório**; o certo é hash, módulo 5):

| Usuário | Senha | Perfil | Pedidos |
|---|---|---|---|
| admin | `Adm!n#2024` | ADMIN | - |
| maria | `abc123` | USER | 100 (Camiseta) |
| joao | `senha456` | USER | 101 (Notebook), 102 (Mouse) |

## 8.2 Como executar

Pré-requisitos: **JDK 25** para `laboratorio-testes/` ou **JDK 17** para `laboratorio-testes-java17/`, e **Maven 3.9+**.

```bash
cd modulo-04-testes-de-seguranca/laboratorio-testes

mvn spring-boot:run      # http://localhost:8080
mvn test                 # 30 testes automatizados
```

Com Java 17, use a cópia compatível:

```bash
cd modulo-04-testes-de-seguranca/laboratorio-testes-java17

mvn spring-boot:run      # http://localhost:8080
mvn test                 # 30 testes automatizados
```

### Cuidado com as portas

| Quem | Porta padrão |
|---|---|
| Esta aplicação | **8080** |
| ZAP e Burp (proxy) | **8080** |

Escolha uma solução (tópico 4.6 do material):

- **mudar a porta do proxy** (recomendado), por exemplo para `8090`; ou
- subir a aplicação em outra porta: `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=18080`.

Se algo já estiver ocupando a 8080 (outra aplicação, outro laboratório), a aplicação não sobe nessa porta: use a segunda opção.

## 8.3 As duas páginas

### Loja de laboratório (`/loja.html`): o alvo do proxy

Uma tela simples com **login, pedidos, compra, perfil e administração**. Cada botão dispara uma requisição real, que você captura no proxy para o ciclo **interceptar → alterar → reenviar → comparar** (tópico 5). No topo escolha a **versão da API** (vulnerável ou segura).

Detalhes que valem na aula:

- os botões de **admin ficam visíveis** mesmo para a Maria (a tela de um usuário comum esconderia). O servidor é quem precisa barrar;
- na versão vulnerável, o front-end **envia o campo `preco`** na compra, e o servidor confia nele;
- a página mostra a **requisição enviada** e a **resposta** para facilitar a comparação com o que o proxy captura.

### Painel de testes (`/`): conferir seus achados

| Item do menu | O que faz | Tópico |
|---|---|---|
| **Bateria de testes A–J** | Repete os 10 testes do material nas duas versões, uma alteração por vez, e mostra status, tamanho e veredito. Clique na linha para ver requisição e resposta | 5.6 a 5.8 |
| **Relatório de achados** | Gera, em Markdown, os registros de achado e o reteste | 5.9 |
| **Headers de segurança** | Compara os headers das duas versões (os que devem e os que não deveriam existir) | 2.5 |
| **Cookies e sessão** | Mostra `HttpOnly`/`Secure`/`SameSite`, o que o JavaScript enxerga e forja `sessao=admin` | 3 |

Resultado esperado da bateria: a versão **vulnerável falha em todos os testes de B a J**; a **segura, em nenhum**.

## 8.4 Os testes A a J (e o que cada um encontra)

| Teste | O que se altera | ❌ Vulnerável | ✅ Segura |
|---|---|---|---|
| **A** linha de base | login de maria | 200 | 200 |
| **B/C** enumeração | senha errada x usuário inexistente | **401 x 404**, mensagens diferentes | **401 x 401**, resposta idêntica |
| **D** aspa simples | `username = '` | **500** com SQL e erro do banco | 401 |
| **E** campo extra | `"role":"ADMIN"` em `PUT /perfil` | **vira ADMIN** | `role` ignorado |
| **F** IDOR | `/pedidos/101` como maria | **200** (pedido do joao) | **404** |
| **G** rota de admin | `/admin/usuarios` como maria | **200** (com senhas) | **403** |
| **H** preço do cliente | `"preco":0.01` | **pedido de R$ 0,01** | preço do banco (R$ 4.500,00) |
| **I** cookie editável | cookie `perfil=ADMIN` | **200** em `/admin/config` | 403 |
| **J** logout | reusar o cookie antigo | **200** | **401** |

Também há achados que aparecem **sem alterar nada**, só lendo as respostas:

- a resposta do login vulnerável **devolve a senha** e o **SQL executado**;
- o cookie `sessao=maria` é **previsível** e sem flags: quem sabe o nome do usuário **forja a sessão**;
- headers `Server` e `X-Powered-By` **vazam a tecnologia** (valores simulados para a aula);
- ausência de `Content-Security-Policy`, `X-Content-Type-Options`, `X-Frame-Options` e demais headers;
- JSON malformado devolve **exceção e pilha** ao cliente.

## 8.5 Onde está a diferença no código

### Sessão

```java
// ❌ vulneravel: o valor do cookie É o nome do usuário; sem flags; logout não invalida nada
ResponseCookie.from("sessao", u.name()).path("/").build();

// ✅ seguro: sessão no servidor, ID aleatório, novo a cada login, invalidada no logout
HttpSession antiga = request.getSession(false);
if (antiga != null) antiga.invalidate();                  // contra fixação
HttpSession nova = request.getSession(true);              // ID novo e imprevisível
// logout: session.invalidate();
```

```properties
# flags do cookie de sessão da API segura
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.same-site=lax
server.servlet.session.cookie.secure=false   # só porque o laboratório roda em HTTP; em HTTPS: true
```

### Login sem enumeração e sem SQL Injection

```java
// ❌ concatenação + mensagens diferentes
"SELECT ... WHERE name = '" + username + "'"   → 404 "Usuário não encontrado" / 401 "Senha incorreta"

// ✅ parâmetro + resposta única + comparação em tempo constante
repo.findUserByName(username);                  // WHERE name = ?
→ 401 "Usuário ou senha inválidos"              // nos dois casos
```

### IDOR e função administrativa

```java
// ❌ busca por id e pronto
repo.findOrderById(id);
// ✅ filtra pelo dono, usando o usuário da SESSÃO; 404 se não for dele
repo.findOrderByIdAndUser(id, usuarioDaSessao.id());

// ❌ admin lê o perfil de um COOKIE editável (ou nem verifica)
"ADMIN".equals(perfilDoCookie)
// ✅ função vinda da sessão do servidor
"ADMIN".equals(usuarioDaSessao.role())
```

### Preço, mass assignment e validação

```java
// ❌ o cliente define o preço e o role
record PedidoVulneravel(Long produtoId, Integer quantidade, BigDecimal preco) {}
record PerfilVulneravel(String email, String role) {}

// ✅ DTOs só com o que o cliente pode enviar; preço vem do banco; quantidade validada (1 a 10)
record PedidoSeguro(Long produtoId, Integer quantidade) {}
record PerfilSeguro(String email) {}
```

### Headers e erros

```java
// ❌ vulneravel: vaza tecnologia e não protege
Server: Apache/2.4.29 (Ubuntu)      X-Powered-By: PHP/5.6.40

// ✅ seguro
Content-Security-Policy, X-Content-Type-Options: nosniff, X-Frame-Options: DENY,
Referrer-Policy, Cache-Control: no-store, Strict-Transport-Security
// erros: detalhe no LOG do servidor, mensagem genérica ao cliente; JSON inválido → 400
```

## 8.6 Por que existe `/api/lab/*`

Dois testes precisam de coisas que o JavaScript do navegador **não consegue**: ler o `Set-Cookie` e reaproveitar um cookie `HttpOnly`. Por isso o laboratório tem rotas auxiliares (que **não** fazem parte das APIs testadas) que usam um **cliente HTTP real no servidor**, como o `curl` ou o proxy fariam:

| Rota | Função |
|---|---|
| `POST /api/lab/reset` | Restaura os dados iniciais (remove pedidos criados, devolve perfis ao normal) |
| `GET /api/lab/cookies` | Faz login nas duas versões e devolve os `Set-Cookie` recebidos |
| `GET /api/lab/logout-test` | Teste J: login → copia o cookie → logout → reusa o cookie antigo |

Isso também ilustra uma lição do módulo: o navegador é só um cliente HTTP, e quem usa outro cliente enxerga e controla tudo.

## 8.7 Roteiro sugerido para a aula

1. Suba o laboratório e abra a **loja** pelo navegador do **proxy**. Confirme que as requisições aparecem no histórico.
2. Faça login como **maria** na versão **vulnerável**. No histórico, analise a requisição e a resposta (cookies, flags, corpo).
3. Execute os testes **B a J** no proxy, **um por vez**, anotando status e tamanho.
4. Repita **os mesmos testes** na versão **segura** e compare.
5. Abra o **painel** (`/`), rode a **bateria A–J** e confira se seus achados batem.
6. Gere o **relatório** e complete com evidências (capturas do proxy).
7. Veja **Headers** e **Cookies** no painel e compare com o que você viu nas DevTools.

## 8.8 Atividades sugeridas

1. Capture o login no proxy e descreva **quais informações vazam** na resposta vulnerável.
2. Mostre, no navegador e **sem nenhuma ferramenta**, que `sessao=maria` é forjável (DevTools → Application → Cookies).
3. No **Repeater**, varra `/pedidos/{id}` de 100 a 105 na versão vulnerável e na segura. Compare os status.
4. Faça login na versão segura, copie o `JSESSIONID`, faça logout e reenvie o cookie antigo com `curl`. Qual o status?
5. **Desafio:** escreva um teste automatizado (MockMvc) que verifique que o **preço do cliente é ignorado** na versão segura.
6. **Desafio:** adicione um limite de tentativas de login (*rate limiting*) à versão segura. Que status devolver? (Prepare o terreno para o módulo 5.)
7. **Reflexão:** por que o `/api/lab/logout-test` precisa rodar no servidor, e o que isso diz sobre o que o JavaScript do navegador consegue (e não consegue) ver?
