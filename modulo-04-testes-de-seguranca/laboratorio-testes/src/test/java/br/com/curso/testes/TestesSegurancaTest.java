package br.com.curso.testes;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Cada teste reproduz um dos testes A a J do material (tópico 5): o MESMO teste encontra a falha
 * na versão vulnerável e é barrado na versão segura.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:teste-mockmvc;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class TestesSegurancaTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    LabRepository repo;

    @BeforeEach
    void reset() {
        repo.reset();
    }

    static String json(String u, String p) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(u.replace("\"", "\\\""), p);
    }

    ResultActions loginV(String u, String p) throws Exception {
        return mvc.perform(post("/vulneravel/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(u, p)));
    }

    ResultActions loginS(String u, String p, MockHttpSession s) throws Exception {
        MockHttpServletRequestBuilder b = post("/seguro/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json(u, p));
        return mvc.perform(s == null ? b : b.session(s));
    }

    /** Faz login na versão segura e devolve a sessão (equivalente ao cookie JSESSIONID). */
    MockHttpSession sessaoSegura(String u, String p) throws Exception {
        return (MockHttpSession) loginS(u, p, null).andExpect(status().isOk()).andReturn().getRequest().getSession();
    }

    static Cookie[] vuln(String nome, String perfil) {
        return new Cookie[] {new Cookie("sessao", nome), new Cookie("perfil", perfil)};
    }

    // =========================================================================== VULNERÁVEL
    @Nested
    @DisplayName("API vulnerável: o que o teste encontra")
    class Vulneravel {

        @Test
        @DisplayName("A. linha de base: login de maria funciona")
        void linhaDeBase() throws Exception {
            loginV("maria", "abc123").andExpect(status().isOk())
                    .andExpect(jsonPath("$.usuario.name").value("maria"));
        }

        @Test
        @DisplayName("B/C. enumeração: usuário inexistente (404) x senha errada (401) revelam quem existe")
        void enumeracao() throws Exception {
            loginV("maria", "errada").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensagem").value("Senha incorreta"));
            loginV("fantasma", "x").andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.mensagem").value("Usuário não encontrado"));
        }

        @Test
        @DisplayName("D. aspa simples quebra a consulta: 500 com SQL e erro do banco vazados")
        void aspaSimples() throws Exception {
            loginV("'", "x").andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.erroDoBanco").exists())
                    .andExpect(jsonPath("$.sqlExecutado").exists());
        }

        @Test
        @DisplayName("resposta do login vaza a senha e o cookie é previsível e sem flags")
        void vazamentoECookie() throws Exception {
            var res = loginV("maria", "abc123").andExpect(jsonPath("$.usuario.password").value("abc123"))
                    .andReturn().getResponse();
            var sessao = res.getHeaders("Set-Cookie").stream().filter(h -> h.startsWith("sessao=")).findFirst().orElseThrow();
            org.junit.jupiter.api.Assertions.assertTrue(sessao.startsWith("sessao=maria"), "ID previsível");
            org.junit.jupiter.api.Assertions.assertFalse(sessao.contains("HttpOnly"));
            org.junit.jupiter.api.Assertions.assertFalse(sessao.contains("SameSite"));
        }

        @Test
        @DisplayName("E. mass assignment: maria envia role=ADMIN e vira ADMIN")
        void massAssignment() throws Exception {
            mvc.perform(put("/vulneravel/perfil").contentType(MediaType.APPLICATION_JSON)
                            .cookie(vuln("maria", "USER"))
                            .content("{\"email\":\"maria@exemplo.com\",\"role\":\"ADMIN\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.usuario.role").value("ADMIN"));
        }

        @Test
        @DisplayName("F. IDOR: maria lê o pedido 101 do joao")
        void idor() throws Exception {
            mvc.perform(get("/vulneravel/pedidos/101").cookie(vuln("maria", "USER")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.descricao").value("Notebook"));
        }

        @Test
        @DisplayName("G. maria acessa /admin/usuarios sem ser admin (e vê as senhas)")
        void adminSemChecagem() throws Exception {
            mvc.perform(get("/vulneravel/admin/usuarios").cookie(vuln("maria", "USER")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Adm!n#2024")));
        }

        @Test
        @DisplayName("H. preço enviado pelo cliente: pedido de R$ 0,01")
        void precoDoCliente() throws Exception {
            mvc.perform(post("/vulneravel/pedidos").contentType(MediaType.APPLICATION_JSON)
                            .cookie(vuln("maria", "USER"))
                            .content("{\"produtoId\":2,\"quantidade\":1,\"preco\":0.01}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.valor").value(0.01));
        }

        @Test
        @DisplayName("H2. quantidade negativa é aceita (sem validação)")
        void quantidadeNegativa() throws Exception {
            mvc.perform(post("/vulneravel/pedidos").contentType(MediaType.APPLICATION_JSON)
                            .cookie(vuln("maria", "USER"))
                            .content("{\"produtoId\":1,\"quantidade\":-5,\"preco\":59.90}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.valor").value(-299.5));
        }

        @Test
        @DisplayName("I. perfil em cookie editável: trocar perfil=USER por ADMIN libera /admin/config")
        void perfilNoCookie() throws Exception {
            mvc.perform(get("/vulneravel/admin/config").cookie(vuln("maria", "USER")))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/vulneravel/admin/config").cookie(vuln("maria", "ADMIN")))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("cookie forjado: sessao=admin dá acesso de admin sem senha")
        void cookieForjado() throws Exception {
            mvc.perform(get("/vulneravel/pedidos").cookie(new Cookie("sessao", "admin")))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("J. logout não invalida nada: o mesmo cookie continua valendo")
        void logoutSemEfeito() throws Exception {
            mvc.perform(post("/vulneravel/auth/logout").cookie(vuln("maria", "USER"))).andExpect(status().isOk());
            mvc.perform(get("/vulneravel/pedidos/100").cookie(vuln("maria", "USER"))).andExpect(status().isOk());
        }

        @Test
        @DisplayName("JSON malformado: 500 com exceção e pilha vazadas ao cliente")
        void pilhaVazada() throws Exception {
            mvc.perform(post("/vulneravel/auth/login").contentType(MediaType.APPLICATION_JSON).content("{ isto nao e json"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.excecao").exists())
                    .andExpect(jsonPath("$.stacktrace").isArray());
        }

        @Test
        @DisplayName("headers: vaza Server/X-Powered-By e não envia headers de segurança")
        void headers() throws Exception {
            mvc.perform(get("/vulneravel/pedidos"))
                    .andExpect(header().string("Server", containsString("Apache")))
                    .andExpect(header().exists("X-Powered-By"))
                    .andExpect(header().doesNotExist("Content-Security-Policy"))
                    .andExpect(header().doesNotExist("X-Content-Type-Options"));
        }
    }

    // ================================================================================ SEGURA
    @Nested
    @DisplayName("API segura: o mesmo teste é barrado")
    class Segura {

        @Test
        @DisplayName("A. linha de base: login de maria funciona e NÃO devolve a senha")
        void linhaDeBase() throws Exception {
            loginS("maria", "abc123", null).andExpect(status().isOk())
                    .andExpect(jsonPath("$.usuario.name").value("maria"))
                    .andExpect(jsonPath("$.usuario.password").doesNotExist());
        }

        @Test
        @DisplayName("B/C. sem enumeração: usuário inexistente e senha errada dão a MESMA resposta")
        void semEnumeracao() throws Exception {
            String a = loginS("maria", "errada", null).andExpect(status().isUnauthorized())
                    .andReturn().getResponse().getContentAsString();
            String b = loginS("fantasma", "x", null).andExpect(status().isUnauthorized())
                    .andReturn().getResponse().getContentAsString();
            org.junit.jupiter.api.Assertions.assertEquals(a, b);
        }

        @Test
        @DisplayName("D. aspa simples é tratada como texto: 401, sem erro 500")
        void aspaSimples() throws Exception {
            loginS("'", "x", null).andExpect(status().isUnauthorized())
                    .andExpect(content().string(not(containsString("SQL"))));
        }

        @Test
        @DisplayName("E. mass assignment ignorado: role continua USER")
        void massAssignment() throws Exception {
            MockHttpSession s = sessaoSegura("maria", "abc123");
            mvc.perform(put("/seguro/perfil").session(s).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"maria@exemplo.com\",\"role\":\"ADMIN\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.usuario.role").value("USER"));
            mvc.perform(get("/seguro/admin/usuarios").session(s)).andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("F. IDOR bloqueado: pedido de outro usuário responde 404; o próprio funciona")
        void idor() throws Exception {
            MockHttpSession s = sessaoSegura("maria", "abc123");
            mvc.perform(get("/seguro/pedidos/101").session(s)).andExpect(status().isNotFound());
            mvc.perform(get("/seguro/pedidos/100").session(s)).andExpect(status().isOk());
        }

        @Test
        @DisplayName("G. /admin/usuarios: 403 para maria, 200 (sem senhas) para admin")
        void admin() throws Exception {
            mvc.perform(get("/seguro/admin/usuarios").session(sessaoSegura("maria", "abc123")))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/seguro/admin/usuarios").session(sessaoSegura("admin", "Adm!n#2024")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("Adm!n#2024"))));
        }

        @Test
        @DisplayName("H. preço do cliente é ignorado: valor vem do banco")
        void precoDoServidor() throws Exception {
            mvc.perform(post("/seguro/pedidos").session(sessaoSegura("maria", "abc123"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"produtoId\":2,\"quantidade\":1,\"preco\":0.01}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.valor").value(4500.00));
        }

        @Test
        @DisplayName("H2. quantidade inválida (-5) é rejeitada com 400")
        void quantidadeInvalida() throws Exception {
            mvc.perform(post("/seguro/pedidos").session(sessaoSegura("maria", "abc123"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"produtoId\":1,\"quantidade\":-5}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("I. cookies 'perfil'/'sessao' forjados não valem nada")
        void cookiesForjados() throws Exception {
            mvc.perform(get("/seguro/admin/config").cookie(vuln("admin", "ADMIN")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("sem login: 401 em todos os recursos")
        void semLogin() throws Exception {
            mvc.perform(get("/seguro/pedidos/100")).andExpect(status().isUnauthorized());
            mvc.perform(get("/seguro/admin/usuarios")).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("J. logout invalida a sessão: reuso da sessão antiga dá 401")
        void logoutInvalida() throws Exception {
            MockHttpSession s = sessaoSegura("maria", "abc123");
            mvc.perform(get("/seguro/pedidos/100").session(s)).andExpect(status().isOk());
            mvc.perform(post("/seguro/auth/logout").session(s)).andExpect(status().isOk());
            org.junit.jupiter.api.Assertions.assertTrue(s.isInvalid());
            mvc.perform(get("/seguro/pedidos/100").session(s)).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("sessão NOVA após o login (contra fixação de sessão)")
        void idMudaNoLogin() throws Exception {
            MockHttpSession antiga = new MockHttpSession();
            String idAntigo = antiga.getId();
            MockHttpSession nova = (MockHttpSession) loginS("maria", "abc123", antiga)
                    .andExpect(status().isOk()).andReturn().getRequest().getSession();
            org.junit.jupiter.api.Assertions.assertNotEquals(idAntigo, nova.getId());
            org.junit.jupiter.api.Assertions.assertTrue(antiga.isInvalid());
        }

        @Test
        @DisplayName("JSON malformado: 400 genérico, sem exceção nem pilha no corpo")
        void erroGenerico() throws Exception {
            mvc.perform(post("/seguro/auth/login").contentType(MediaType.APPLICATION_JSON).content("{ isto nao e json"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string(not(containsString("Exception"))))
                    .andExpect(content().string(not(containsString("jackson"))));
        }

        @Test
        @DisplayName("headers: tem os de segurança e não vaza tecnologia")
        void headers() throws Exception {
            mvc.perform(get("/seguro/pedidos"))
                    .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(header().string("X-Frame-Options", "DENY"))
                    .andExpect(header().exists("Referrer-Policy"))
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(header().doesNotExist("X-Powered-By"))
                    .andExpect(header().doesNotExist("Server"));
        }
    }
}
