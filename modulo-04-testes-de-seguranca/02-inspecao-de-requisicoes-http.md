# 2. Inspeção de requisições HTTP

> **Ambiente:** somente o laboratório do curso (ou instalação local própria).

## 2.1 Por que inspecionar o tráfego?

No módulo 1 você viu o que é HTTP. Agora você o usará como **ferramenta de análise**: quase tudo que importa para segurança está **visível no tráfego**.

```text
Tela que o usuário vê   →  apenas a aparência
Requisição e resposta   →  a verdade sobre o que a aplicação faz
```

Inspecionar requisições permite descobrir: quais **parâmetros** existem (inclusive os que a tela não mostra), onde estão os **identificadores**, o que vai em **cookies** e **headers**, o que a aplicação **vaza** nas respostas e se a **autorização** é verificada no servidor.

## 2.2 Anatomia de uma requisição

Exemplo do laboratório:

```http
POST /api/login HTTP/1.1
Host: laboratorio.local
Content-Type: application/json
Content-Length: 44
Cookie: tema=escuro

{
  "username": "joao",
  "password": "123456"
}
```

| Parte | No exemplo | O que observar em segurança |
|---|---|---|
| **Método** | `POST` | `GET` não deveria alterar dados; dados sensíveis não devem ir em `GET` (ficam em logs e histórico) |
| **URL / caminho** | `/api/login` | Padrões previsíveis (`/pedidos/101`), rotas "escondidas" |
| **Versão** | `HTTP/1.1` | — |
| **Host** | `laboratorio.local` | Para qual servidor vai |
| **Headers** | `Content-Type`, `Cookie`... | Tokens, cookies, informações do cliente |
| **Parâmetros** | na URL (`?q=...`) ou no corpo | **Tudo** que o cliente envia é controlável por ele |
| **Body** | JSON com usuário e senha | Campos extras aceitos? Dados sensíveis em texto claro (sem HTTPS)? |

### Onde um parâmetro pode estar

```text
Na URL (path):     GET /pedidos/101
Na query string:   GET /busca?q=camiseta&ordenar=nome
No corpo (form):   POST  username=joao&password=123456
No corpo (JSON):   POST  {"username":"joao"}
Em header:         Authorization: Bearer ...
Em cookie:         Cookie: JSESSIONID=...
```

> Para quem testa, **todos** esses lugares são entradas. Para quem desenvolve, **todos** precisam ser tratados como não confiáveis.

## 2.3 Anatomia de uma resposta

```http
HTTP/1.1 200 OK
Content-Type: application/json
Set-Cookie: JSESSIONID=7F3A9B...; Path=/; HttpOnly; SameSite=Lax
Content-Security-Policy: default-src 'self'
X-Content-Type-Options: nosniff
Server: Apache-Coyote/1.1

{"mensagem":"Login realizado com sucesso","usuario":{"name":"joao","role":"USER"}}
```

| Parte | O que observar em segurança |
|---|---|
| **Status code** | Diferenças entre respostas revelam comportamento (ver 2.4) |
| **Headers de segurança** | `Content-Security-Policy`, `X-Content-Type-Options`... presentes? |
| **`Set-Cookie`** | Atributos `HttpOnly`, `Secure`, `SameSite` |
| **`Server` / `X-Powered-By`** | Vazam tecnologia e versão |
| **Body** | Dados demais? Mensagens de erro detalhadas? Stack trace? SQL? |

## 2.4 Status codes que importam para segurança

| Código | Significado | O que ele revela a quem testa |
|---|---|---|
| **200** OK | Sucesso | O recurso existe e foi entregue |
| **201** Created | Criado | Uma gravação ocorreu |
| **301/302** | Redirecionamento | Para onde a aplicação manda o usuário (login? erro?) |
| **400** Bad Request | Requisição inválida | A validação funcionou |
| **401** Unauthorized | **Não autenticado** | Falta identificar-se |
| **403** Forbidden | **Autenticado, sem permissão** | A autorização funcionou (e confirma que o recurso existe) |
| **404** Not Found | Não encontrado | Não existe, **ou** não é seu (quando a aplicação oculta) |
| **405** Method Not Allowed | Método não aceito | A rota existe, mas só para outros verbos |
| **500** Internal Server Error | Erro no servidor | Entrada inesperada quebrou algo: **sinal de alerta** |

### Lendo os códigos como um analista

```text
GET /pedidos/100  (Maria, dono)       → 200   normal
GET /pedidos/101  (Maria, de outro)   → 200   ❌ IDOR!
                                      → 404   ✅ ocultou
                                      → 403   ✅ negou (revela que existe)
GET /admin/usuarios (Maria)           → 200   ❌ falta de controle de acesso
                                      → 403   ✅ negou
POST /login com aspa simples          → 500   ❌ erro de banco: indício de SQLi
                                      → 401   ✅ tratou como texto comum
```

> Um **500** causado por entrada do usuário quase sempre merece investigação: a aplicação não esperava aquilo.

## 2.5 Headers de segurança que você deve procurar

| Header | Para que serve | Efeito se ausente |
|---|---|---|
| `Content-Security-Policy` | Restringe de onde scripts podem vir | XSS tem mais chance de executar |
| `Strict-Transport-Security` (HSTS) | Obriga o uso de HTTPS | Possível rebaixamento para HTTP |
| `X-Content-Type-Options: nosniff` | Impede o navegador de "adivinhar" o tipo do arquivo | Arquivos interpretados como script |
| `X-Frame-Options` / `frame-ancestors` | Impede a página de ser colocada em `iframe` de outro site | *Clickjacking* |
| `Referrer-Policy` | Controla o que vai no `Referer` | Vazamento de URLs |
| `Cache-Control` | Controla o cache | Dados sensíveis guardados em cache |
| `Set-Cookie` (atributos) | Protege os cookies | Roubo e abuso de sessão |

E os que **não** deveriam existir:

| Header | Problema |
|---|---|
| `Server: Apache/2.4.1 (Ubuntu)` | Revela software e versão: ajuda a procurar falhas conhecidas |
| `X-Powered-By: PHP/5.6` | Idem |
| Mensagens de erro/stack trace no corpo | Revelam estrutura interna |

## 2.6 Ferramenta 1: DevTools do navegador (aba Network)

Disponível em todo navegador, sem instalação. Abra com **F12** (ou botão direito → Inspecionar).

### Passo a passo

1. Abra **DevTools → Network** (Rede).
2. Marque **Preserve log** (para não perder as requisições em redirecionamentos).
3. Realize a ação (por exemplo, o login).
4. Clique na requisição na lista.
5. Examine as abas: **Headers** (request e response), **Payload** (corpo enviado), **Response** (corpo recebido), **Cookies**.

### O que registrar sempre

```text
Método e URL:           POST /api/login
Status:                 200
Parâmetros enviados:    username, password
Cookies enviados:       tema=escuro
Cookies recebidos:      JSESSIONID (HttpOnly? Secure? SameSite?)
Headers de segurança:   CSP presente? nosniff? HSTS?
Corpo da resposta:      traz mais dados do que a tela mostra?
```

### Truque útil: "Copy as cURL"

Botão direito na requisição → **Copy → Copy as cURL**. Você obtém o comando exato para reproduzir a requisição fora do navegador.

## 2.7 Ferramenta 2: `curl` (linha de comando)

`curl` envia requisições "puras", sem a ajuda (nem as restrições) do navegador.

```bash
# GET simples, mostrando headers da resposta
curl -i http://localhost:8080/seguro/busca?q=camiseta

# Só os headers
curl -I http://localhost:8080/

# POST com JSON
curl -i -X POST http://localhost:8080/vulneravel/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"maria","password":"abc123"}'

# Enviando um cookie
curl -i http://localhost:8080/pedidos/100 -H 'Cookie: JSESSIONID=abc123'

# Mostrando requisição e resposta completas (verbose)
curl -v http://localhost:8080/
```

| Opção | Efeito |
|---|---|
| `-i` | Inclui os headers da resposta na saída |
| `-I` | Faz uma requisição `HEAD` e mostra só os headers |
| `-v` | Mostra a requisição enviada e a resposta |
| `-X MÉTODO` | Define o método HTTP |
| `-H 'Nome: valor'` | Adiciona um header |
| `-d 'dados'` | Corpo da requisição |
| `-b 'cookie=valor'` | Envia cookies |
| `-c arquivo` | Guarda cookies recebidos |
| `-G --data-urlencode` | Monta a query string codificando os valores |

> **Lição importante:** se o `curl` consegue fazer, **o atacante também consegue**, sem passar por botão, formulário ou validação de JavaScript.

## 2.8 Comparar "normal" com "anormal"

A técnica mais valiosa de análise: **compare respostas**.

| Teste | Status | Tamanho | Mensagem | Observação |
|---|---:|---:|---|---|
| Usuário válido + senha errada | 401 | 45 | "Usuário ou senha inválidos" | normal |
| Usuário inexistente + qualquer | 401 | 45 | "Usuário ou senha inválidos" | **igual**: bom |
| Usuário inexistente | 404 | 30 | "Usuário não encontrado" | ❌ permite descobrir quais usuários existem |

Sinais de que algo diferente aconteceu: **status** diferente, **tamanho** diferente, **tempo de resposta** diferente, **redirecionamento** diferente, **cookie** novo.

### Enumeração de usuários: um exemplo de achado

Mensagens diferentes para "usuário não existe" e "senha errada" permitem ao atacante **descobrir quais usuários existem**. Correção: **a mesma resposta** para os dois casos, no mesmo tempo aproximado.

## 2.9 Informações que as respostas costumam vazar

Procure ativamente:

- comentários HTML com dados internos (`<!-- TODO: remover senha admin -->`);
- campos extras no JSON (`"senha":"..."`, `"role":"ADMIN"`, `"id_interno"`);
- stack traces e mensagens de banco de dados;
- versões de software em headers;
- caminhos de arquivos do servidor;
- tokens e chaves em JavaScript do front-end;
- endpoints "escondidos" listados em arquivos JavaScript.

> Se a resposta traz **mais do que a tela mostra**, é dado que o cliente não deveria receber. Esconder na tela **não é proteger**.

## Fixando

1. Cite três lugares onde um parâmetro pode estar em uma requisição.
2. Qual a diferença entre 401 e 403?
3. Por que um 500 causado por uma aspa merece atenção?
4. Que header ajuda a mitigar XSS, e qual obriga o uso de HTTPS?
5. Por que mensagens diferentes para "usuário inexistente" e "senha errada" são um problema?

<details>
<summary>Respostas</summary>

1. Query string, corpo (form/JSON), header, cookie, caminho da URL.
2. 401: não autenticado. 403: autenticado, mas sem permissão.
3. Indica que a entrada foi interpretada de forma inesperada (indício de injeção).
4. `Content-Security-Policy` e `Strict-Transport-Security` (HSTS).
5. Permitem descobrir quais usuários existem (enumeração). A resposta deve ser igual nos dois casos.
</details>
