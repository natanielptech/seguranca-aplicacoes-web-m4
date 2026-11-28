# 7. Resumo, checklist e glossário

## 7.1 O módulo em uma página

```text
PENTEST
  O quê:       avaliação de segurança AUTORIZADA, que tenta explorar falhas e mede o impacto
  Não é:       teste funcional (o que deve funcionar) nem apenas varredura de scanner
  Antes de tudo: autorização por escrito, escopo, regras de engajamento
  Ética:       mínimo impacto, confidencialidade, prova de conceito inofensiva, divulgação responsável

REQUISIÇÕES HTTP
  Tudo que o cliente envia é entrada controlável: URL, query, corpo, headers, cookies
  Status codes e diferenças entre respostas revelam comportamento (401/403/404/500)
  Procure: headers de segurança ausentes, vazamento de informação, mensagens diferentes

COOKIES E SESSÕES
  Sessão = estado no servidor; o cookie carrega só o ID
  Atributos: HttpOnly (contra roubo por XSS), Secure (HTTPS), SameSite (contra CSRF)
  Falhas: sequestro, fixação, CSRF, sessão que não expira/invalida, dado de autorização em cookie

FERRAMENTAS
  DevTools e curl (observar) → proxy ZAP/Burp (interceptar) → scanner (automatizar)
  Alerta ≠ prova: validar manualmente; scanners não entendem regras de negócio

INTERCEPTAÇÃO
  Interceptar → analisar → alterar UMA coisa → reenviar → comparar com a linha de base
  Registrar evidência reproduzível
```

## 7.2 Conexão com os módulos anteriores

| Falha | Módulo | Como você a encontra com as ferramentas deste módulo |
|---|---|---|
| SQL Injection | 2 | Aspa simples no Repeater → 500 com erro de banco |
| XSS | 3 | Payload inofensivo (`<b>`) → refletido no HTML sem codificação |
| IDOR | 3 | Trocar `/pedidos/100` por `/101` → 200 |
| Falta de controle de função | 3 | Chamar `/admin/...` como usuário comum → 200 |
| Mass assignment | 3 | Campo `"role":"ADMIN"` extra no corpo |
| Cookies sem flags | 4 | DevTools → Application; `document.cookie` |

## 7.3 Checklist do analista

### Antes de testar

- [ ] Tenho **autorização por escrito**?
- [ ] O **escopo** está claro (e o que está **fora**)?
- [ ] O ambiente é de **teste**, com dados fictícios?
- [ ] Sei como agir se encontrar **dados pessoais reais**?
- [ ] Tenho um contato de emergência?

### Durante o teste

- [ ] Registrei a **linha de base** (comportamento normal)?
- [ ] Altero **uma variável por vez**?
- [ ] Comparo **status, tamanho, mensagem, tempo e cookies**?
- [ ] Parei quando a **prova de conceito** foi suficiente?
- [ ] Evito scan ativo fora do ambiente autorizado?

### Cookies e sessão

- [ ] `HttpOnly`, `Secure` e `SameSite` presentes no cookie de sessão?
- [ ] O ID é **aleatório** e muda após o login?
- [ ] O logout **invalida** a sessão no servidor?
- [ ] Há expiração por inatividade?
- [ ] Nenhum dado de autorização em cookie editável?

### Depois do teste

- [ ] Validei cada alerta manualmente (descartei falsos positivos)?
- [ ] Cada achado tem passos, evidência, impacto, severidade e correção?
- [ ] Desliguei o **proxy** e removi o **certificado** de testes?
- [ ] Limpei o histórico (contém sessões e senhas)?
- [ ] Planejei o **reteste** após as correções?

## 7.4 Glossário

| Termo | Significado |
|---|---|
| **Pentest** | Teste de intrusão: avaliação de segurança autorizada que tenta explorar falhas |
| **Escopo** | O que está autorizado a ser testado (e o que não está) |
| **Regras de engajamento** | Acordo sobre técnicas, horários e limites do teste |
| **Caixa-preta / cinza / branca** | Nível de conhecimento prévio do testador (nenhum / parcial / total) |
| **Análise de vulnerabilidades** | Levantamento de falhas conhecidas, geralmente automatizado |
| **Prova de conceito (PoC)** | Demonstração mínima e inofensiva de que a falha existe |
| **Divulgação responsável** | Comunicar a falha ao responsável, sem expô-la publicamente antes da correção |
| **Bug bounty** | Programa que autoriza pesquisadores a testar dentro de regras e recompensa achados |
| **Proxy de interceptação** | Intermediário entre navegador e aplicação que permite ler e alterar o tráfego |
| **Intercept / Break** | Pausar uma requisição antes de ela seguir |
| **Repeater / Request Editor** | Ferramenta para editar e reenviar requisições |
| **Linha de base** | Resposta do comportamento normal, usada para comparação |
| **Scan passivo** | Análise apenas do tráfego observado, sem enviar ataques |
| **Scan ativo** | Envio de requisições de teste/ataque; exige autorização |
| **Fuzzing** | Enviar muitos valores a um campo para observar as respostas |
| **Falso positivo** | Alerta de falha que não existe |
| **Falso negativo** | Falha existente que a ferramenta não detectou |
| **Cookie** | Dado que o servidor pede ao navegador para guardar e reenviar |
| **Sessão** | Estado de login mantido no servidor, identificado por um session ID |
| **Session ID** | Identificador da sessão; quem o possui é tratado como o usuário |
| **HttpOnly** | Atributo que impede o JavaScript de ler o cookie |
| **Secure** | Atributo que restringe o cookie a conexões HTTPS |
| **SameSite** | Atributo que limita o envio do cookie em requisições de outros sites |
| **Session hijacking** | Uso do session ID de outra pessoa |
| **Session fixation** | O atacante define o ID da sessão antes do login da vítima |
| **CSRF** | Forçar o navegador da vítima a enviar uma requisição autenticada sem a intenção dela |
| **Token anti-CSRF** | Valor imprevisível exigido em requisições que alteram estado |
| **HSTS** | Cabeçalho que obriga o navegador a usar HTTPS |
| **CSP** | Cabeçalho que restringe de onde scripts podem vir |
| **Enumeração de usuários** | Descobrir quais usuários existem a partir de diferenças nas respostas |
| **Evidência** | Registro reproduzível (requisição, resposta, passos) de um achado |
| **Severidade** | Classificação da gravidade (baixa, média, alta, crítica) |
| **Reteste** | Repetir o teste após a correção para confirmar que funcionou |

## 7.5 Perguntas frequentes

**"Posso testar o site de uma empresa só para ver se é seguro?"**
Não, sem autorização. Boa intenção não é defesa legal. Use seu laboratório, ambientes de treino (como os da PortSwigger Web Security Academy) ou programas de *bug bounty* com regras publicadas.

**"O scanner não achou nada. A aplicação é segura?"**
Não necessariamente. Scanners têm falsos negativos e não entendem regras de negócio. O teste manual é indispensável.

**"Qual é melhor: ZAP ou Burp?"**
Ambos são ótimos. O ZAP é gratuito com scanner incluso; o Burp Community é muito usado para análise manual, mas sem scanner. Para aprender, use qualquer um e domine o ciclo interceptar → alterar → reenviar → comparar.

**"`HttpOnly` resolve o XSS?"**
Não. Impede o roubo do cookie por JavaScript, mas o script ainda executa e pode agir em nome do usuário.

**"Se uso HTTPS, ainda preciso do atributo `Secure`?"**
Sim. Ele garante que o cookie **nunca** seja enviado por HTTP, por exemplo se o usuário acessar uma versão sem criptografia.

**"Posso usar ZAP/Burp no meu navegador do dia a dia?"**
Não é recomendado. O proxy enxerga senhas e cookies. Use um navegador ou perfil separado e desligue o proxy ao terminar.

## 7.6 Referências para aprofundar

- OWASP Web Security Testing Guide (WSTG): <https://owasp.org/www-project-web-security-testing-guide/>
- OWASP ZAP: <https://www.zaproxy.org/>
- Burp Suite Community: <https://portswigger.net/burp/communitydownload>
- OWASP Session Management Cheat Sheet: <https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html>
- OWASP Cross-Site Request Forgery Prevention Cheat Sheet: <https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html>
- OWASP HTTP Headers Cheat Sheet: <https://cheatsheetseries.owasp.org/cheatsheets/HTTP_Headers_Cheat_Sheet.html>
- MDN: cookies (`Set-Cookie`): <https://developer.mozilla.org/pt-BR/docs/Web/HTTP/Headers/Set-Cookie>
- PortSwigger Web Security Academy (laboratórios gratuitos): <https://portswigger.net/web-security>

## 7.7 Próximo módulo

**Módulo 5: Desenvolvimento Seguro.**

Você passou três módulos **encontrando** falhas. O módulo 5 reúne as **defesas**, do lado de quem desenvolve: validação de entrada, proteção contra SQL Injection e XSS, armazenamento seguro de senhas (hash e salt), autenticação multifator e segurança de APIs.

```text
Módulos 2 a 4:  encontrar e entender falhas (SQLi, XSS, acesso, sessão, testes)
Módulo 5:       construir de forma segura (validação, senhas, MFA, APIs)
Módulo 6:       auditoria e projeto final
```
