# 6. Laboratório e exercícios

> Execute o laboratório **somente** no ambiente do curso ou em instalação local própria.

## 6.1 Laboratório guiado: o ciclo do aluno

Você vai reproduzir, **sozinho**, o ciclo completo de uma análise. São sete etapas:

```text
1. ACESSAR → 2. IDENTIFICAR → 3. INTERCEPTAR → 4. ANALISAR → 5. ALTERAR → 6. REENVIAR → 7. ANALISAR A RESPOSTA
```

### Etapa 1: Acessar a aplicação

- Suba o laboratório (`http://localhost:8080`).
- Abra o navegador do **proxy** (ZAP ou Burp), com o proxy em outra porta (por exemplo, `8090`).
- Acesse a aplicação e navegue: login, busca, pedidos.
- **Entregável:** confirme que as requisições aparecem no histórico do proxy.

### Etapa 2: Identificar uma requisição

- No histórico, escolha **uma** requisição interessante (por exemplo, `GET /pedidos/100` ou `POST /login`).
- **Entregável:** anote método, URL, parâmetros, cookies e headers relevantes.

### Etapa 3: Interceptar

- Ligue a interceptação (**Break** / **Intercept on**).
- Repita a ação no navegador e veja a requisição **pausada**.
- **Entregável:** captura de tela da requisição interceptada.

### Etapa 4: Analisar

Antes de alterar, responda por escrito:

- Quais parâmetros o **cliente** controla?
- Algum deles parece **identificador** (id) ou **dado de autorização** (perfil, preço)?
- O cookie de sessão tem `HttpOnly`, `Secure` e `SameSite`?
- A resposta traz **mais dados** do que a tela mostra?

### Etapa 5: Alteração controlada

- Envie a requisição ao **Repeater / Request Editor**.
- Altere **uma coisa por vez**, de forma **controlada** (sempre com a conta e os dados de teste):
  1. o **id** do pedido (`100` → `101`);
  2. a **senha** (para uma errada);
  3. um **campo extra** (`"role":"ADMIN"`);
  4. o **preço**, se houver;
  5. o **cookie** (remover, ou usar o de outro usuário de teste).

### Etapa 6: Reenviar

- Reenvie cada variação e registre **status**, **tamanho** e **mensagem**.
- **Entregável:** tabela de comparação (modelo no tópico 5.8).

### Etapa 7: Analisar a resposta

- Compare cada variação com a **linha de base**.
- Classifique cada uma: ✅ comportamento correto ou ❌ possível falha.
- Para cada ❌, escreva o **registro de achado** (modelo no tópico 5.9).

## 6.2 Exercícios

### Nível 1: Conceitos

**1.** Marque **V** ou **F**:

| Afirmação | V/F |
|---|:---:|
| Um pentest pode ser feito em qualquer site, desde que sem causar dano | |
| Scanners automáticos encontram todas as falhas de controle de acesso | |
| Um proxy permite alterar uma requisição antes de ela chegar ao servidor | |
| Se o campo está oculto na tela, o cliente não consegue alterá-lo | |
| `HttpOnly` impede que um script faça requisições em nome do usuário | |
| Um alerta do scanner já é prova de vulnerabilidade | |
| Scan ativo é seguro para rodar em produção | |

**2.** Diferencie **teste funcional**, **análise de vulnerabilidades** e **pentest**.

**3.** Liste cinco itens que devem constar na autorização de um teste de segurança.

**4.** O que é um **falso positivo** e um **falso negativo**? Dê um exemplo de cada.

### Nível 2: Análise de requisições e respostas

**5.** Interprete cada resposta (qual a conclusão de segurança?):

| Requisição (como maria) | Resposta |
|---|---|
| `GET /pedidos/101` (do joao) | 200 com os dados do pedido |
| `GET /admin/usuarios` | 403 |
| `POST /login` com `'` no usuário | 500 com mensagem de erro SQL |
| `POST /login`, usuário inexistente | 404 "Usuário não encontrado" |
| `POST /login`, senha errada | 401 "Senha incorreta" |

**6.** Analise este `Set-Cookie` e aponte os problemas:

```http
Set-Cookie: sessao=maria; Path=/
```

**7.** Analise estes headers de resposta e aponte o que melhorar:

```http
HTTP/1.1 200 OK
Server: Apache/2.4.29 (Ubuntu)
X-Powered-By: PHP/5.6.40
Content-Type: text/html
```

**8.** Uma tabela de comparação mostra, para `POST /login`:

| Teste | Status | Tamanho |
|---|---:|---:|
| maria + senha errada | 401 | 45 |
| fantasma + qualquer | 401 | 38 |

Há algum problema? Como corrigir?

### Nível 3: Aplicação

**9.** Você interceptou `POST /pedidos` com `{"produtoId":1,"quantidade":1,"preco":59.90}`. Descreva **três testes** que faria e o resultado esperado de uma aplicação segura em cada um.

**10.** Descreva o teste para verificar se o **logout invalida a sessão** no servidor. Que status você espera em uma aplicação correta?

**11.** O scanner reportou "Cookie sem flag HttpOnly" para o cookie `tema=escuro`. É uma falha séria? Explique como você validaria e classificaria.

**12.** Monte o **registro de achado** completo para o exercício 5 (primeira linha: IDOR).

**13.** Monte a **tabela de comparação** (teste, alteração, status, observação, conclusão) para pelo menos cinco variações de uma requisição de sua escolha.

### Desafios de reflexão

**14.** Por que "validar no formulário" não impede um atacante que usa um proxy?

**15.** Um colega diz: "Rodei o scanner e não achou nada, então a aplicação é segura". O que você responde?

**16.** Você encontra, durante um teste autorizado, uma planilha com CPFs reais de clientes. O que faz?

## 6.3 Gabarito

### Nível 1

**1.** F, F, V, F, F, F, F.

- Pentest exige **autorização**, não só ausência de dano.
- Scanners **não** conhecem as regras de negócio (IDOR passa).
- O cliente controla tudo que envia; o proxy o altera.
- `HttpOnly` impede ler o cookie, não o script de fazer requisições.
- Todo alerta precisa ser **validado manualmente**.
- O scan ativo envia payloads e pode alterar dados e gerar carga: só em ambiente de teste autorizado.

**2.**

| | O que é |
|---|---|
| Teste funcional | Verifica se o que **deve** funcionar funciona |
| Análise de vulnerabilidades | Lista falhas conhecidas, geralmente com scanner |
| Pentest | Tenta **explorar** falhas, medindo impacto, com autorização e relatório |

**3.** Por exemplo: autorização por escrito, escopo (o que pode ser testado), o que está fora do escopo, janela de tempo, técnicas permitidas, tratamento de dados pessoais, contato de emergência, confidencialidade.

**4.** Falso positivo: o scanner aponta "possível XSS" em um campo que é codificado corretamente. Falso negativo: o scanner não detecta um IDOR em `/pedidos/{id}`.

### Nível 2

**5.**

| Resposta | Conclusão |
|---|---|
| 200 no pedido de outro | ❌ **IDOR** (falta verificar o dono) |
| 403 no admin | ✅ Autorização por função funcionando |
| 500 com erro SQL | ❌ Indício de **SQL Injection** e **vazamento de informação** |
| 404 "Usuário não encontrado" | ❌ **Enumeração de usuários** |
| 401 "Senha incorreta" | ❌ Também revela que o usuário existe (mensagem deveria ser igual em ambos os casos) |

**6.** Problemas: sem `HttpOnly`, sem `Secure`, sem `SameSite`, sem expiração, e o **valor é previsível** (`maria`): qualquer um pode forjar a sessão de outra pessoa trocando o nome. Deveria ser um ID **aleatório** gerado pelo servidor.

**7.** `Server` e `X-Powered-By` revelam software e versão (e as versões citadas são antigas): remover/ocultar. Faltam `Content-Security-Policy`, `X-Content-Type-Options`, `Strict-Transport-Security` e demais headers de segurança.

**8.** Sim: o **tamanho** é diferente (45 x 38), embora o status seja o mesmo. Isso permite **enumerar usuários** (descobrir quais existem). Correção: mesma mensagem, mesmo tamanho e tempo de resposta aproximado para os dois casos.

### Nível 3

**9.** Por exemplo:

| Teste | Alteração | Resultado esperado (aplicação segura) |
|---|---|---|
| 1 | `preco` → `0.01` | O servidor **ignora** o preço enviado e usa o do banco (ou rejeita com 400) |
| 2 | `quantidade` → `-5` | 400: validação rejeita valores inválidos |
| 3 | `produtoId` → id inexistente | 404/400, sem erro 500 nem stack trace |

**10.** Copiar o `JSESSIONID` antes do logout, fazer logout, reenviar uma requisição autenticada com o ID antigo. Esperado: **401** (ou redirecionamento ao login).

**11.** Em geral **não é séria**: `tema` é preferência, sem dado sensível. Validação: confirmar que o cookie **não é de sessão nem carrega dados de autorização**. Classificar como baixo risco/informativo, e priorizar o cookie de sessão. Registrar como falso positivo de relevância baixa, com justificativa.

**12.**

```text
Título:       IDOR em consulta de pedidos
Local:        GET /pedidos/{id}
Categoria:    OWASP Top 10: Broken Access Control
Pré-condição: autenticado como "maria" (USER)
Passos:       1. Login como maria; 2. GET /pedidos/100 → 200; 3. alterar para /pedidos/101
Evidência:    200 OK com pedido do "joao" (anexar requisição e resposta)
Impacto:      Leitura de dados de qualquer cliente (LGPD)
Severidade:   Alta
Correção:     Filtrar o pedido pelo dono usando o usuário da sessão; responder 404
```

**13.** Resposta livre. Verifique: uma alteração por vez, linha de base presente, status e tamanho registrados, conclusão (✅/❌) justificada.

### Desafios

**14.** Porque o proxy altera a requisição **depois** da validação do navegador. A validação do cliente é só conveniência; a segurança está na validação **no servidor**.

**15.** Scanners têm falsos negativos e não entendem regras de negócio (IDOR, preço, fluxos). "Não achou nada" significa "não achou o que ele sabe procurar". É preciso **teste manual** e revisão das regras de autorização.

**16.** **Parar** de acessar os dados, **não copiar nem divulgar**, e comunicar **imediatamente** o contato definido na autorização, conforme o contrato e a LGPD. Registrar apenas o necessário (sem expor os dados).

## 6.4 Modelo de relatório do laboratório

```markdown
# Relatório: Laboratório de Testes de Segurança

**Aluno:** ______   **Data:** ______   **Ambiente:** laboratório local
**Ferramentas:** DevTools / ZAP / Burp Community   **Escopo:** http://localhost:8080

## 1. Mapeamento
Rotas, parâmetros, perfis e fluxos identificados.

## 2. Linha de base (comportamento normal)
Requisições e respostas normais.

## 3. Testes realizados
| # | O que foi alterado | Status | Tamanho | Observação | Conclusão |
|---|---|---:|---:|---|---|

## 4. Achados
(Um registro de achado por falha: título, local, categoria, pré-condição, passos,
 evidência, impacto, severidade, correção sugerida.)

## 5. Falsos positivos / itens descartados
Alertas de ferramentas que não se confirmaram, com justificativa.

## 6. Conclusões e recomendações
```

## 6.5 Autoavaliação

Marque o que você já consegue fazer sozinho:

- [ ] Explicar o que é pentest e como difere de teste funcional e de scanner
- [ ] Citar o que deve constar em uma autorização de teste
- [ ] Ler requisição e resposta HTTP e apontar pontos de atenção
- [ ] Interpretar status codes sob a ótica de segurança
- [ ] Verificar as flags de um cookie de sessão
- [ ] Explicar fixação de sessão e CSRF e suas defesas
- [ ] Configurar um proxy (ZAP ou Burp) e capturar tráfego do laboratório
- [ ] Interceptar, alterar e reenviar uma requisição
- [ ] Comparar uma resposta com a linha de base
- [ ] Validar um alerta de scanner e registrar uma evidência
