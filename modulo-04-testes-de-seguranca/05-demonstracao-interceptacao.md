# 5. Demonstração prática: interceptar, alterar e reenviar

> **Ambiente:** somente o laboratório do curso (ou instalação local própria). Nunca teste em sistemas de terceiros.

## 5.1 Objetivo

Mostrar, passo a passo, o ciclo central de um teste manual:

```text
INTERCEPTAR → ANALISAR → ALTERAR (de forma controlada) → REENVIAR → COMPARAR
```

```text
Browser
   ↓
Proxy  ◀── aqui você pausa, lê e altera
   ↓
Aplicação
```

Usaremos o **ZAP** ou o **Burp**; os passos são equivalentes. Ao final, você vai demonstrar que **nada que vem do cliente é confiável**.

## 5.2 Preparação

1. Suba o laboratório (por exemplo, o do módulo 2 ou 3) em `http://localhost:8080`.
2. Abra o proxy em **outra porta** (por exemplo, `8090`; veja o tópico 4.6).
3. Abra o **navegador do proxy** (ZAP: *Manual Explore*; Burp: *Open browser*).
4. Acesse o laboratório e confirme que as requisições aparecem no **histórico**.
5. Deixe a interceptação **desligada** por enquanto.

| Equivalência | ZAP | Burp |
|---|---|---|
| Ver o histórico | Aba *History* | *Proxy → HTTP history* |
| Pausar requisições | *Break* (ícone verde/vermelho) | *Intercept on* |
| Editar e reenviar | *Request Editor* / *Resend* | *Send to Repeater* |

## 5.3 Cenário

Aplicação de laboratório com contas de teste:

| name | password | role |
|---|---|---|
| admin | Adm!n#2024 | ADMIN |
| maria | abc123 | USER |
| joao | senha456 | USER |

Endpoints usados nesta demonstração:

| Método | Rota | Regra esperada |
|---|---|---|
| `POST` | `/login` | Autentica com usuário e senha |
| `GET` | `/pedidos/{id}` | Só o **dono** do pedido acessa |
| `GET` | `/admin/usuarios` | Somente **ADMIN** |
| `POST` | `/pedidos` | Cria pedido; **o servidor** define o preço |

## 5.4 Etapa 1: Capturar e entender a requisição

Faça login como **maria** no navegador do proxy. No histórico, localize a requisição:

```http
POST /login HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{"username":"maria","password":"abc123"}
```

Resposta:

```http
HTTP/1.1 200 OK
Set-Cookie: JSESSIONID=7F3A9B...; Path=/; HttpOnly; SameSite=Lax
Content-Type: application/json

{"mensagem":"Login realizado com sucesso","usuario":{"name":"maria","role":"USER"}}
```

**Analise e anote:** método, URL, parâmetros, cookies recebidos (flags!), corpo da resposta (mais dados do que a tela mostra?).

## 5.5 Etapa 2: Interceptar uma requisição ao vivo

1. Ligue a interceptação (**Break** no ZAP / **Intercept on** no Burp).
2. No navegador, tente fazer login novamente.
3. A requisição **fica pausada** no proxy: o navegador "trava" esperando.
4. Você pode **ler** e **editar** a requisição antes de enviá-la.

```text
Navegador ─(requisição)─▶ [PROXY: PAUSADA, VOCÊ EDITA] ─▶ Aplicação
```

5. Clique em **Forward / Continue** (ou **Drop** para descartar) e desligue a interceptação.

> Dica: para uma análise com vários testes, é mais produtivo **mandar a requisição ao Repeater** do que interceptar a cada vez.

## 5.6 Etapa 3: Alterar e reenviar de forma controlada

Envie a requisição de login ao **Repeater** (Burp) ou **Request Editor** (ZAP). Agora você pode variar e reenviar quantas vezes quiser.

### Teste A: Comportamento normal (linha de base)

```json
{"username":"maria","password":"abc123"}
```
**Esperado:** 200. Esta é sua **referência** para comparar.

### Teste B: Senha errada

```json
{"username":"maria","password":"errada"}
```
**Esperado:** 401, "Usuário ou senha inválidos".

### Teste C: Usuário inexistente

```json
{"username":"fantasma","password":"qualquer"}
```
**Compare com o teste B:** status, tamanho e mensagem são **idênticos**? Se não, há **enumeração de usuários**.

### Teste D: Entrada inesperada (aspa simples)

```json
{"username":"'","password":"x"}
```
**Observe:** 401 (tratou como texto) ou **500** (a aplicação quebrou: indício de SQL Injection, módulo 2)?

### Teste E: Campo extra

```json
{"username":"maria","password":"abc123","role":"ADMIN"}
```
**Observe:** a resposta mudou? O `role` voltou como `ADMIN`? (Indício de *mass assignment*, módulo 3.)

## 5.7 Etapa 4: Alterando o que "só o cliente deveria controlar"

Esta é a parte mais didática: a tela **não oferece** essas opções, mas o proxy permite.

### Teste F: IDOR: trocar o identificador

Logada como **maria**, abra um pedido dela e capture:

```http
GET /pedidos/100 HTTP/1.1
Cookie: JSESSIONID=sessao-da-maria
```

No Repeater, altere **só o número**:

```http
GET /pedidos/101 HTTP/1.1
Cookie: JSESSIONID=sessao-da-maria
```

| Resultado | Interpretação |
|---|---|
| 200 com pedido do João | ❌ **IDOR**: falta verificar o dono |
| 404 | ✅ Ocultou |
| 403 | ✅ Negou |

### Teste G: Chamar uma rota "escondida"

```http
GET /admin/usuarios HTTP/1.1
Cookie: JSESSIONID=sessao-da-maria
```

| Resultado | Interpretação |
|---|---|
| 200 com lista de usuários | ❌ Falta de controle de acesso por função |
| 403 | ✅ Autorização funcionando |

### Teste H: Preço enviado pelo cliente

A tela de compra mostra o preço, e o front-end envia no corpo:

```http
POST /pedidos HTTP/1.1
Content-Type: application/json

{"produtoId":1,"quantidade":1,"preco":59.90}
```

Altere o valor:

```json
{"produtoId":1,"quantidade":1,"preco":0.01}
```

| Resultado | Interpretação |
|---|---|
| Pedido criado por R$ 0,01 | ❌ **Falha de regra de negócio**: o servidor confia no preço do cliente |
| Preço ignorado/recalculado no servidor | ✅ O servidor consulta o preço no banco |

### Teste I: Cookie ou campo oculto editável

Se houver um cookie como `perfil=USER` ou um `<input type="hidden" name="perfil" value="USER">`, altere para `ADMIN` e reenvie.

| Resultado | Interpretação |
|---|---|
| Passa a funcionar como admin | ❌ Autorização baseada em dado do cliente |
| Ignorado | ✅ O perfil vem da sessão no servidor |

### Teste J: Sessão após logout

1. Copie o `JSESSIONID`.
2. Faça **logout**.
3. Reenvie uma requisição autenticada com o ID antigo.

| Resultado | Interpretação |
|---|---|
| 200 | ❌ O logout não invalida a sessão no servidor |
| 401 | ✅ A sessão foi invalidada |

## 5.8 Etapa 5: Comparar e concluir

Monte a tabela de comparação, que é o coração da análise:

| Teste | O que foi alterado | Status | Tamanho | Observação | Conclusão |
|---|---|---:|---:|---|---|
| A | nada (linha de base) | 200 | 112 | login ok | referência |
| B | senha errada | 401 | 45 | mensagem genérica | ✅ |
| C | usuário inexistente | 401 | 45 | **igual** ao B | ✅ |
| D | aspa simples | 500 | 280 | erro de banco | ❌ indício de SQLi |
| F | `/pedidos/101` | 200 | 130 | pedido de outro | ❌ IDOR |
| G | `/admin/usuarios` | 403 | 40 | negado | ✅ |
| H | preço 0.01 | 201 | 60 | aceito | ❌ confiança no cliente |

> Os números (tamanhos) são ilustrativos. O importante é o **método**: mudar **uma coisa por vez**, reenviar e **comparar com a linha de base**.

## 5.9 Registrando a evidência

Cada achado precisa ser **reproduzível por outra pessoa**:

```text
Título:       IDOR em consulta de pedidos
Local:        GET /pedidos/{id}
Categoria:    OWASP Top 10: Broken Access Control
Pré-condição: autenticado como "maria" (USER)
Passos:       1. Login como maria
              2. GET /pedidos/100 → 200 (pedido dela)
              3. Alterar para GET /pedidos/101
Evidência:    200 OK com o pedido do "joao" (anexar requisição e resposta)
Impacto:      Leitura de dados pessoais e comerciais de qualquer cliente (LGPD)
Severidade:   Alta
Correção:     Verificar o dono do pedido no servidor (módulo 3) e responder 404
```

### O que anexar como evidência

- a **requisição** completa (método, URL, headers relevantes, corpo);
- a **resposta** completa (status, headers, corpo);
- uma **captura de tela** do proxy;
- o **horário** e a **conta usada**;
- **sem** dados pessoais reais além do mínimo necessário (no laboratório, só contas de teste).

## 5.10 Pontos de atenção

- Altere **uma variável por vez**: senão você não sabe o que causou a mudança.
- Sempre tenha uma **linha de base** (a requisição normal).
- **Pare** quando a prova de conceito for suficiente. Não varra a aplicação inteira.
- O objetivo é **entender e corrigir**, não "invadir".
- **Desligue** o proxy e **limpe** o histórico ao terminar (ele guarda cookies e senhas).

## Fixando

1. Qual a vantagem do Repeater/Request Editor sobre interceptar manualmente cada requisição?
2. Por que alterar uma variável por vez?
3. O que o teste H (preço) revela sobre a aplicação?
4. Como saber se o logout realmente invalida a sessão?
5. Que informações compõem um bom registro de evidência?

<details>
<summary>Respostas</summary>

1. Permite reenviar variações quantas vezes quiser e comparar respostas, sem ficar pausando o navegador.
2. Para saber exatamente qual mudança causou a diferença na resposta.
3. Que o servidor confia em um valor (preço) enviado pelo cliente; o preço deve ser consultado no servidor.
4. Copiar o ID antes do logout e reenviá-lo depois: se a resposta for 401, foi invalidada; se for 200, não.
5. Título, local, categoria, pré-condição, passos, requisição/resposta, impacto, severidade e correção sugerida.
</details>
