# 3. Cookies e sessões

> **Ambiente:** somente o laboratório do curso (ou instalação local própria).

## 3.1 O problema: HTTP não tem memória

O HTTP é **sem estado** (*stateless*): cada requisição é independente. O servidor não "lembra" que você fez login há um minuto.

```text
Requisição 1:  POST /login        → "ok, você é a Maria"
Requisição 2:  GET  /pedidos      → "quem é você?"   ← o servidor esqueceu
```

A solução é dar ao navegador uma **credencial temporária** que ele reapresenta a cada requisição: o **cookie de sessão**.

## 3.2 O que são cookies?

**Cookie** é um pequeno dado que o servidor pede ao navegador para guardar e **reenviar automaticamente** em requisições seguintes ao mesmo site.

```http
# O servidor envia:
HTTP/1.1 200 OK
Set-Cookie: tema=escuro; Path=/; Max-Age=31536000

# O navegador, nas próximas requisições, devolve:
GET /pedidos HTTP/1.1
Cookie: tema=escuro
```

Cookies servem a vários fins: **sessão** (quem está logado), **preferências** (tema, idioma), **rastreamento** (analytics e publicidade).

## 3.3 O que é uma sessão?

**Sessão** é o "estado de login" que o **servidor** guarda: *"o identificador X pertence à Maria, que entrou às 14h e tem perfil USER"*. O navegador guarda só o **identificador** (session ID); os dados ficam no servidor.

```text
NAVEGADOR                              SERVIDOR
 guarda apenas:                         guarda:
 JSESSIONID = 7F3A9B...    ─────▶      7F3A9B... → { usuário: maria, role: USER }
```

### Como o servidor identifica o usuário?

```text
Login
  ↓
Servidor autentica (usuário e senha conferem)
  ↓
Sessão criada (novo ID aleatório, guardado no servidor)
  ↓
Cookie enviado (Set-Cookie: JSESSIONID=...)
  ↓
Navegador armazena o cookie
  ↓
Cookie enviado nas próximas requisições (Cookie: JSESSIONID=...)
  ↓
Servidor busca o ID, descobre quem é e aplica a autorização
```

> **Quem tem o session ID, é o usuário.** O servidor não pergunta a senha de novo. Por isso o session ID vale tanto quanto a senha enquanto a sessão estiver ativa.

### Propriedades de um bom session ID

| Propriedade | Por quê |
|---|---|
| **Aleatório e imprevisível** | Senão o atacante adivinha o ID de outro usuário |
| **Longo** (muita entropia) | Impede tentativa e erro |
| **Gerado pelo servidor** | Nunca aceitar um ID escolhido pelo cliente |
| **Novo a cada login** | Evita *session fixation* |
| **Expira** | Reduz a janela de abuso |
| **Invalidado no logout** | O ID antigo deixa de valer de fato |

Um ID previsível seria desastroso:

```text
sessao=1001   sessao=1002   sessao=1003   ← o atacante só soma 1
sessao=maria  sessao=joao                 ← o atacante só troca o nome
```

## 3.4 Atributos de segurança dos cookies

```http
Set-Cookie: JSESSIONID=7F3A9B; Path=/; Max-Age=1800; HttpOnly; Secure; SameSite=Lax
```

| Atributo | O que faz | Protege contra |
|---|---|---|
| **`HttpOnly`** | O JavaScript **não consegue ler** o cookie | Roubo do cookie por XSS (`document.cookie`) |
| **`Secure`** | O cookie só trafega por **HTTPS** | Interceptação em redes sem criptografia |
| **`SameSite`** | Limita o envio do cookie em requisições originadas de **outros sites** | CSRF |
| `Path` | Em quais caminhos o cookie é enviado | Escopo (não é segurança forte) |
| `Domain` | Quais (sub)domínios recebem o cookie | Evite escopo mais amplo que o necessário |
| `Max-Age` / `Expires` | Quando o cookie expira | Janela de abuso |

### `SameSite` em detalhe

| Valor | Comportamento |
|---|---|
| `Strict` | O cookie **nunca** é enviado em requisições vindas de outro site |
| `Lax` | Enviado em navegações simples (clicar em um link), **não** em requisições de formulários/imagens/`fetch` de outros sites. É o padrão da maioria dos navegadores |
| `None` | Enviado sempre (exige `Secure`). Necessário só para casos de integração entre sites |

### O que `HttpOnly` NÃO faz

```text
HttpOnly impede:    document.cookie  (ler o cookie)
HttpOnly NÃO impede: o script injetado de FAZER REQUISIÇÕES em nome da vítima
                     (o navegador envia o cookie sozinho)
```

Ou seja: `HttpOnly` reduz o dano do XSS, **mas não substitui a correção do XSS** (módulo 3).

## 3.5 Demonstração: observando cookies no navegador

1. Abra **DevTools → Application → Cookies** (no Firefox: **Storage → Cookies**).
2. Faça login no laboratório e observe a lista.
3. Para o cookie de sessão, confira as colunas **HttpOnly**, **Secure** e **SameSite**.
4. No **Console**, digite `document.cookie`. O cookie `HttpOnly` **não aparece**.
5. Em **Network**, veja o `Set-Cookie` na resposta do login e o `Cookie` nas requisições seguintes.

```text
Login (POST /login)
   resposta: Set-Cookie: sessao=...; HttpOnly; SameSite=Lax
Próxima requisição (GET /pedidos)
   requisição: Cookie: sessao=...      ← enviado automaticamente
```

Perguntas para registrar:

- O cookie tem `HttpOnly`? `Secure`? `SameSite`?
- O valor parece **aleatório** ou **previsível**?
- Muda **após o login**? Muda **após o logout**?
- Qual a **expiração**?

## 3.6 Ataques e falhas de sessão

### a) Sequestro de sessão (*session hijacking*)

O atacante obtém o session ID da vítima e o usa.

| Como o ID é obtido | Defesa |
|---|---|
| XSS lendo `document.cookie` | `HttpOnly` + corrigir o XSS |
| Interceptação em rede sem HTTPS | `Secure` + HTTPS em todo o site (+ HSTS) |
| ID em URL (`?sessionid=...`) vazando em logs/`Referer` | **Nunca** colocar o ID na URL |
| ID previsível | ID aleatório gerado pelo servidor |

### b) Fixação de sessão (*session fixation*)

O atacante **define** o ID da sessão antes do login da vítima; quando ela se autentica, o atacante já conhece o ID e passa a ser "ela".

```text
1. Atacante obtém um ID válido:             sessao=AAA
2. Faz a vítima usar esse ID (link/cookie)
3. Vítima faz login                          sessao=AAA agora é "maria logada"
4. Atacante usa sessao=AAA                   → entra como Maria
```

**Correção:** **trocar o ID da sessão após o login** (`changeSessionId`). O Spring Security faz isso por padrão.

### c) CSRF: Cross-Site Request Forgery

O navegador envia cookies **automaticamente**. Um site malicioso pode fazer o navegador da vítima disparar uma requisição para o site legítimo, **com o cookie dela**:

```html
<!-- Em um site malicioso: o navegador da vítima envia o cookie da loja -->
<form action="https://loja.com/perfil/email" method="POST">
  <input name="email" value="atacante@x.com">
</form>
<script>document.forms[0].submit()</script>
```

**Defesas:**

| Defesa | Como ajuda |
|---|---|
| `SameSite=Lax` ou `Strict` | O navegador não envia o cookie em requisições originadas de outros sites |
| **Token anti-CSRF** | Um valor imprevisível exigido em cada requisição que altera estado |
| Verificar `Origin`/`Referer` | Rejeita requisições vindas de outros sites |
| Não alterar estado em `GET` | Evita CSRF por um simples link/imagem |

### d) Sessão que não expira ou não é invalidada

| Falha | Consequência |
|---|---|
| Sem expiração por inatividade | Computador compartilhado fica logado indefinidamente |
| Logout só apaga o cookie no navegador | O ID antigo continua válido no servidor; quem o copiou ainda entra |
| Sessão simultânea ilimitada | Difícil perceber o uso indevido |

**Correção:** expiração por inatividade e absoluta; **invalidar a sessão no servidor** no logout.

### e) Dados sensíveis em cookies editáveis

```text
Cookie: perfil=USER        ← o cliente muda para ADMIN
Cookie: usuarioId=2        ← o cliente muda para 1
Cookie: preco=59.90        ← o cliente muda para 0.01
```

O cookie é **dado do cliente**. Perfil, identidade e preço devem vir **do servidor** (sessão). Se usar token (JWT), ele precisa ser **assinado e validado** no servidor.

## 3.7 Boas práticas (Spring Boot)

```properties
# application.properties
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.secure=true
server.servlet.session.cookie.same-site=lax
server.servlet.session.timeout=30m
```

```java
// Spring Security: troca o ID no login e invalida no logout
http.sessionManagement(s -> s.sessionFixation(f -> f.changeSessionId()))
    .logout(l -> l.invalidateHttpSession(true).deleteCookies("JSESSIONID"));
```

| Boa prática | Motivo |
|---|---|
| `HttpOnly`, `Secure`, `SameSite` em todo cookie de sessão | Camadas contra XSS, rede e CSRF |
| HTTPS em **todo** o site | Sem HTTPS, `Secure` e cookies não protegem na rede |
| ID novo após o login | Evita fixação |
| Expiração por inatividade | Reduz a janela de abuso |
| Invalidar no servidor no logout | O ID antigo realmente morre |
| Nunca dados de autorização em cookie editável | O cliente controla o cookie |
| Não registrar session IDs em logs | Quem lê o log vira a vítima |

## 3.8 Reteste: o cookie está bem configurado?

| Verificação | Como | Esperado |
|---|---|---|
| `HttpOnly` | `document.cookie` no console | Cookie de sessão **não** aparece |
| `Secure` | DevTools → Application → Cookies | Marcado (em HTTPS) |
| `SameSite` | idem | `Lax` ou `Strict` |
| ID muda após login | Comparar antes e depois | **Diferente** |
| Logout invalida | Copiar o ID, fazer logout, reutilizar o ID com `curl` | **401** |
| Expiração | Coluna *Expires/Max-Age* | Definida e curta |
| Imprevisibilidade | Gerar vários IDs | Sem padrão |

```bash
# Teste de logout: o ID antigo precisa parar de funcionar
curl -i http://localhost:8080/pedidos -H 'Cookie: JSESSIONID=ID_COPIADO_ANTES_DO_LOGOUT'
# Esperado após o logout: 401 (ou redirecionamento para o login)
```

## Fixando

1. Por que o servidor precisa de cookies para "lembrar" o usuário?
2. O que `HttpOnly` protege e o que ele **não** protege?
3. Qual atributo ajuda a reduzir o risco de CSRF?
4. O que é fixação de sessão e qual a correção?
5. Por que `perfil=USER` em um cookie é um problema?

<details>
<summary>Respostas</summary>

1. Porque o HTTP não guarda estado; o cookie carrega o identificador da sessão a cada requisição.
2. Protege o cookie contra **leitura** por JavaScript (roubo via XSS). Não impede o script de fazer requisições em nome da vítima.
3. `SameSite` (`Lax` ou `Strict`), junto com token anti-CSRF.
4. O atacante define o ID antes do login da vítima. Correção: trocar o ID da sessão após o login.
5. Porque o cookie é editável pelo cliente; o perfil deve vir da sessão no servidor.
</details>
