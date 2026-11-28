# 4. Ferramentas de análise

> **Ambiente:** somente o laboratório do curso (ou instalação local própria). Nunca aponte estas ferramentas para sistemas sem autorização.

## 4.1 O panorama: três níveis de ferramentas

```text
NÍVEL 1: OBSERVAR       DevTools, curl                 (ver o tráfego)
NÍVEL 2: INTERCEPTAR    Proxy (ZAP, Burp)              (pausar, ler e alterar o tráfego)
NÍVEL 3: AUTOMATIZAR    Scanner (ZAP), Fuzzer          (testar em escala)
```

| Ferramenta | Custo | Para que serve melhor |
|---|---|---|
| **DevTools** | Gratuita (já no navegador) | Observar requisições, cookies, DOM e console |
| **curl** | Gratuita | Reproduzir e variar requisições na linha de comando |
| **OWASP ZAP** | Gratuita e de código aberto | Proxy + scanner automático + manual, bom para aprender |
| **Burp Suite Community** | Gratuita (edição limitada) | Proxy e Repeater muito usados em análise manual |

> Ferramentas **ajudam**, mas quem entende o que a aplicação *deveria* fazer é você. Um scanner não sabe que a Maria não podia ver o pedido do João.

## 4.2 Como funciona um proxy de interceptação

Normalmente o navegador fala direto com a aplicação. Com um **proxy**, ele passa por um "intermediário" que você controla:

```text
SEM PROXY:
  Navegador ───────────────────────────────▶ Aplicação

COM PROXY:
  Navegador ──▶ [ PROXY ] ──▶ Aplicação
                   │
                   ├─ registra tudo (histórico)
                   ├─ pausa a requisição (interceptar)
                   ├─ permite LER e ALTERAR
                   └─ permite REENVIAR variações
```

O proxy escuta em uma porta local (por exemplo, `127.0.0.1:8090`) e o navegador é configurado para enviar o tráfego a ele.

### O que isso prova

```text
O navegador é só um cliente HTTP.
Tudo que ele envia pode ser visto e alterado ANTES de chegar ao servidor.
```

Por isso: validação de formulário, campos ocultos, `maxlength`, botões desabilitados, preços e perfis enviados pelo cliente **não são segurança**.

### Cuidados importantes

| Cuidado | Por quê |
|---|---|
| Use **apenas no laboratório** | O proxy enxerga **senhas e cookies em texto claro** |
| Use um **navegador/perfil separado** para testes | Evita interceptar sua navegação pessoal |
| **Desligue** o proxy ao terminar | Senão sua internet "para" ou passa por ele |
| Defina o **escopo** | Registre e teste só o que foi autorizado |
| Não envie o histórico do proxy a terceiros | Contém sessões e dados |

## 4.3 Ferramenta 1: DevTools (recapitulação)

Já vista no tópico 2. O que ela faz **bem**: ver requisições, `Set-Cookie`, cabeçalhos, DOM e erros de CSP no **Console**; **Copy as cURL** e **Copy as fetch**; editar e reenviar uma requisição (Firefox: *Edit and Resend*; Chrome: copiar como `fetch` e rodar no Console).

O que ela **não** faz: pausar e alterar uma requisição **antes** de ela sair, e varrer a aplicação automaticamente. Para isso entram os proxies.

## 4.4 Ferramenta 2: OWASP ZAP

**ZAP** (*Zed Attack Proxy*) é um projeto gratuito e de código aberto da OWASP. É um **proxy** com **scanner automático**, ótimo para aprender.

Download: <https://www.zaproxy.org/download/>

### Conceitos do ZAP

| Conceito | Significado |
|---|---|
| **Sites / Histórico** | Árvore de URLs e lista cronológica de requisições capturadas |
| **Manual Explore** | Abre um navegador **já configurado** com o proxy: o jeito mais fácil de começar |
| **Break (interceptar)** | Pausa requisições/respostas para você editar antes de seguir |
| **Resend / Request Editor** | Edita e reenvia uma requisição, comparando respostas |
| **Spider** | Rastreia links para mapear a aplicação |
| **Passive scan** | Analisa o tráfego que já passou, **sem enviar nada extra** (seguro) |
| **Active scan** | **Envia ataques de teste** (payloads) à aplicação: só com autorização |
| **Fuzzer** | Substitui um campo por muitos valores e mostra as respostas |
| **Alerts** | Achados classificados por risco e confiança |
| **Contexto / Escopo** | Define quais URLs são alvo; o modo *Protected* só permite atacar o que está no contexto |

### Passo a passo básico

1. Abra o ZAP e **mude a porta do proxy** se necessário (ver 4.6).
2. Use **Manual Explore**, informe a URL do laboratório e abra o navegador do ZAP.
3. Navegue pelo laboratório: faça login, busque, abra pedidos. O ZAP registra tudo.
4. Veja a árvore **Sites** e o **Histórico**.
5. Em **Alerts**, leia o que a análise **passiva** encontrou.
6. (Opcional, **apenas no laboratório**) rode um **Active Scan** no contexto do laboratório.

### Lendo os alertas

| Campo | Significado |
|---|---|
| **Risk** (risco) | High, Medium, Low, Informational: impacto potencial |
| **Confidence** (confiança) | Quão certo o ZAP está de que é real |
| **URL / Parameter** | Onde foi encontrado |
| **Evidence** | O trecho da resposta que motivou o alerta |
| **Solution** | Sugestão de correção |

> **Alerta não é prova.** Todo alerta precisa ser **confirmado manualmente** antes de virar achado. Veja 4.7.

### Scan passivo x ativo

| | Passivo | Ativo |
|---|---|---|
| O que faz | Observa o tráfego existente | **Envia requisições maliciosas** de teste |
| Risco | Praticamente nenhum | Pode **alterar/apagar dados**, gerar carga, disparar alertas |
| Quando usar | Sempre que estiver explorando | **Somente** em ambiente autorizado e de teste |
| Exemplos de achados | Cabeçalhos ausentes, cookies sem flags | SQL Injection, XSS, falhas de configuração |

> **Nunca rode scan ativo em produção ou em sistemas de terceiros.** Ele pode gravar lixo no banco, disparar e-mails, travar o serviço e é, sem autorização, tentativa de invasão.

## 4.5 Ferramenta 3: Burp Suite Community

**Burp Suite** (PortSwigger) é uma das ferramentas mais usadas por profissionais. A edição **Community** é gratuita.

Download: <https://portswigger.net/burp/communitydownload>

### O que a edição Community tem (e não tem)

| Recurso | Community | Observação |
|---|:---:|---|
| **Proxy** (interceptar) | ✅ | Núcleo da ferramenta |
| **Repeater** (reenviar variações) | ✅ | Muito usado em análise manual |
| **Decoder** | ✅ | Codificar/decodificar (URL, Base64, HTML) |
| **Comparer** | ✅ | Compara duas respostas |
| **Navegador embutido** | ✅ | Já configurado com o proxy |
| **Intruder** | ⚠️ | Existe, mas com velocidade limitada |
| **Scanner automático** | ❌ | Exclusivo da edição paga |
| Salvar projeto | ❌ | Projetos são temporários |

### Conceitos do Burp

| Conceito | Significado |
|---|---|
| **Proxy → Intercept** | Liga/desliga a interceptação |
| **HTTP history** | Histórico de tudo que passou |
| **Send to Repeater** | Envia a requisição para ser editada e reenviada à vontade |
| **Repeater** | Altera uma parte, clica **Send**, compara a resposta |
| **Target → Scope** | Define o que é alvo |
| **Open browser** | Navegador Chromium já configurado com o proxy |

### Passo a passo básico

1. Abra o Burp (projeto temporário).
2. Em **Proxy**, clique em **Open browser** e acesse o laboratório.
3. Deixe **Intercept off** e navegue: tudo cai em **HTTP history**.
4. Escolha uma requisição, botão direito → **Send to Repeater**.
5. No **Repeater**, altere um valor e clique em **Send**.
6. Compare a resposta com a original.
7. Para pausar requisições antes de chegarem, ligue **Intercept on**.

## 4.6 Montando o ambiente do laboratório

### Conflito de portas (um problema real)

As aplicações de laboratório usam a porta **8080**, e **ZAP e Burp também escutam na 8080 por padrão**. Escolha uma solução:

| Opção | Como |
|---|---|
| **Mudar a porta do proxy** (recomendado) | ZAP: *Tools → Options → Network → Local Servers/Proxies*. Burp: *Proxy → Proxy settings → editar o listener* → use, por exemplo, `8090` |
| Mudar a porta da aplicação | `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` |

### Navegador e `localhost`

Alguns navegadores **contornam o proxy** para `localhost` e `127.0.0.1`. Se o tráfego do laboratório não aparecer no histórico:

- use o **navegador embutido** do ZAP (*Manual Explore*) ou do Burp (*Open browser*), que já tratam isso; ou
- acesse o laboratório por outro nome/endereço da máquina (por exemplo, o IP da rede local); ou
- ajuste a lista de exceções de proxy do navegador de testes.

### HTTPS e certificado do proxy

Para ler tráfego **HTTPS**, o proxy gera um certificado próprio, que precisa ser confiado pelo navegador de testes. No laboratório (`http://localhost`) **não é necessário**.

| Cuidado | Por quê |
|---|---|
| Instale o certificado **só** no navegador/perfil de testes | Quem tem a chave do certificado pode interceptar HTTPS |
| **Remova** o certificado ao terminar | Evita deixar uma "porta aberta" |
| Nunca o instale em máquinas de terceiros | Isso seria interceptação |

## 4.7 Falsos positivos e falsos negativos

| Termo | Significado | Exemplo |
|---|---|---|
| **Falso positivo** | A ferramenta aponta uma falha que **não existe** | "Possível XSS" em um campo que é escapado |
| **Falso negativo** | A ferramenta **não vê** uma falha que existe | IDOR (o scanner não sabe de quem é o pedido) |
| **Verdadeiro positivo** | Falha real, corretamente detectada | Cookie de sessão sem `HttpOnly` |

### Como validar um alerta (fluxo do analista)

```text
1. LER o alerta (onde, qual parâmetro, qual evidência)
2. REPRODUZIR manualmente (Repeater / navegador / curl)
3. CONFIRMAR o comportamento (a resposta mostra mesmo o problema?)
4. MEDIR o impacto (o que um atacante conseguiria?)
5. REGISTRAR a evidência  OU  marcar como falso positivo (com justificativa)
```

### O que scanners costumam achar bem e mal

| Bem | Mal |
|---|---|
| Cabeçalhos de segurança ausentes | Falhas de **controle de acesso** (IDOR) |
| Cookies sem `HttpOnly`/`Secure`/`SameSite` | **Regras de negócio** (preço negativo, cupom repetido) |
| Versões de software expostas | Fluxos com várias etapas |
| XSS refletido e SQLi simples | Falhas lógicas e de autorização |
| Mensagens de erro detalhadas | Qualquer coisa que dependa de **contexto** |

## 4.8 Qual ferramenta usar quando?

| Situação | Ferramenta |
|---|---|
| "O que a página realmente envia?" | DevTools → Network |
| "Esse cookie tem as flags certas?" | DevTools → Application |
| Reproduzir/variar uma requisição rapidamente | `curl` |
| Pausar e alterar uma requisição no meio do caminho | ZAP (*Break*) ou Burp (*Intercept*) |
| Testar variações de um mesmo pedido, várias vezes | Burp **Repeater** ou ZAP **Request Editor** |
| Mapear a aplicação e ver cabeçalhos ausentes | ZAP (Spider + passivo) |
| Testar muitos valores em um campo | ZAP **Fuzzer** / Burp **Intruder** (limitado) |
| Varredura ampla em ambiente autorizado | ZAP **Active Scan** |

## 4.9 Boas práticas ao usar as ferramentas

- **Autorização e escopo primeiro** (tópico 1).
- Comece **passivo**; só depois, e com autorização, passe ao ativo.
- Trabalhe em **ambiente de teste** com dados fictícios.
- **Anote tudo** (requisição, resposta, horário) para gerar evidência.
- **Confirme manualmente** cada alerta.
- Não confie só no scanner: **raciocine sobre as regras de negócio**.
- Ao terminar: **desligue o proxy**, remova certificados e limpe o histórico (contém sessões).

## Fixando

1. O que um proxy permite que as DevTools não permitem?
2. Qual a diferença entre scan passivo e ativo? Qual exige mais cuidado?
3. Por que ZAP/Burp e o laboratório podem conflitar na porta 8080?
4. Cite um tipo de falha que scanners costumam **não** encontrar e explique o motivo.
5. Que passos transformam um alerta do scanner em um achado confiável?

<details>
<summary>Respostas</summary>

1. Pausar e alterar a requisição **antes** de chegar ao servidor, além de reenviar variações e varrer a aplicação.
2. O passivo só observa o tráfego existente; o ativo **envia payloads de ataque**, e por isso só deve ser usado com autorização e em ambiente de teste.
3. Porque ambos escutam na porta 8080 por padrão. Solução: mudar a porta do proxy (ou da aplicação).
4. IDOR/controle de acesso e regras de negócio: o scanner não conhece quem deveria acessar o quê.
5. Ler, reproduzir manualmente, confirmar o comportamento, medir o impacto e registrar a evidência (ou descartar como falso positivo).
</details>
