# Módulo 4 — Testes de Segurança em Aplicações Web

**Carga horária:** 3 horas
**Pré-requisito:** Módulos 1 a 3 (HTTP, OWASP Top 10, SQL Injection, XSS e controle de acesso)

> **Aviso:** todos os testes deste módulo devem ser realizados **somente** no laboratório do curso ou em ambientes próprios. Testar sistemas de terceiros sem autorização é crime.

---

## O que você vai aprender

Ao final deste módulo você será capaz de:

- explicar o que é um **teste de intrusão (pentest)** e diferenciá-lo de teste funcional e de análise de vulnerabilidades;
- explicar por que **autorização, escopo e ética** vêm antes de qualquer teste;
- **ler e analisar** requisições e respostas HTTP como um analista de segurança;
- explicar como **cookies e sessões** funcionam e o papel de `HttpOnly`, `Secure` e `SameSite`;
- usar as **DevTools**, o **OWASP ZAP** e o **Burp Suite Community** para observar o tráfego;
- **interceptar, alterar e reenviar** uma requisição em ambiente controlado;
- registrar **evidências** de forma profissional.

## Como estudar

Este módulo muda o ponto de vista: nos módulos 2 e 3 você viu **a falha e o código**; agora você vai **testar como quem avalia** a aplicação, sem depender de ler o código.

```text
CONCEITO → EXEMPLO → DEMONSTRAÇÃO → ANÁLISE → REGISTRO DE EVIDÊNCIA → LABORATÓRIO
```

## Roteiro (3 horas)

| # | Arquivo | Conteúdo | Tempo |
|---|---|---|---:|
| 1 | [01-pentest-conceitos-e-etica.md](01-pentest-conceitos-e-etica.md) | O que é pentest, tipos, fases, autorização, ética e legislação | 30 min |
| 2 | [02-inspecao-de-requisicoes-http.md](02-inspecao-de-requisicoes-http.md) | Anatomia de requisição/resposta, headers de segurança, DevTools, `curl` | 30 min |
| 3 | [03-cookies-e-sessoes.md](03-cookies-e-sessoes.md) | Cookies, sessão, atributos de segurança, ataques e correções | 35 min |
| 4 | [04-ferramentas-de-analise.md](04-ferramentas-de-analise.md) | DevTools, OWASP ZAP, Burp Suite Community, proxy | 30 min |
| 5 | [05-demonstracao-interceptacao.md](05-demonstracao-interceptacao.md) | Interceptar, alterar e reenviar uma requisição, passo a passo | 25 min |
| 6 | [06-laboratorio-e-exercicios.md](06-laboratorio-e-exercicios.md) | Laboratório guiado (7 etapas), exercícios, gabarito e relatório | 25 min |
| 7 | [07-resumo-e-glossario.md](07-resumo-e-glossario.md) | Resumo, checklist, glossário, referências | 5 min |
| 8 | [08-laboratorio-java-testes.md](08-laboratorio-java-testes.md) | Projeto Java/Spring Boot para testar com proxy: API vulnerável x segura, painel e loja ([Java 25](laboratorio-testes), [Java 17](laboratorio-testes-java17)) | extra |

## Mapa do módulo

```text
        Testar com autorização
                 │
                 ▼
     ┌───────────┴───────────┐
     ▼                       ▼
 Entender o tráfego     Entender a identidade
 (requisição HTTP)      (cookies e sessão)
     │                       │
     └───────────┬───────────┘
                 ▼
        Ferramentas (DevTools, ZAP, Burp)
                 │
                 ▼
   Interceptar → Analisar → Alterar → Reenviar → Comparar
                 │
                 ▼
          Registrar a evidência
```

## A ideia que conecta tudo

Nos módulos anteriores, a regra foi: **nunca confie no cliente**. Neste módulo você vai **ser** o cliente malicioso, com as mesmas ferramentas que ele usaria, para ver na prática por que essa regra existe.

```text
O navegador é APENAS UM cliente HTTP.
Quem usa um proxy pode ver e alterar TUDO o que ele envia e recebe.
```

Por isso: validação só no front-end, campos ocultos, preços enviados pelo cliente e cookies editáveis **não são segurança**.
