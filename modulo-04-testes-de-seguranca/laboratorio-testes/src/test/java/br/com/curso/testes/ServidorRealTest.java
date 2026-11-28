package br.com.curso.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Testes com o servidor Tomcat de verdade (porta aleatória). Necessários para o que o MockMvc não
 * simula: as flags do cookie de sessão e o reaproveitamento de um cookie HttpOnly após o logout.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:teste-servidor;DB_CLOSE_DELAY=-1")
class ServidorRealTest {

    @LocalServerPort
    int port;

    @Autowired
    LabRepository repo;

    private JsonNode get(String caminho) throws Exception {
        HttpResponse<String> r = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + caminho)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, r.statusCode());
        return JsonMapper.builder().build().readTree(r.body());
    }

    private static List<String> lista(JsonNode no) {
        return no.valueStream().map(JsonNode::asString).toList();
    }

    @Test
    @DisplayName("cookies: a versão segura envia JSESSIONID com HttpOnly e SameSite; a vulnerável, sem flags")
    void flagsDosCookies() throws Exception {
        repo.reset();
        JsonNode c = get("/api/lab/cookies");

        List<String> seguro = lista(c.get("seguro"));
        String jsessionid = seguro.stream().filter(s -> s.startsWith("JSESSIONID=")).findFirst().orElseThrow();
        assertTrue(jsessionid.contains("HttpOnly"), jsessionid);
        assertTrue(jsessionid.toLowerCase().contains("samesite=lax"), jsessionid);
        assertFalse(jsessionid.startsWith("JSESSIONID=maria"), "ID não pode ser previsível");

        List<String> vuln = lista(c.get("vulneravel"));
        assertTrue(vuln.stream().anyMatch(s -> s.startsWith("sessao=maria")));
        assertTrue(vuln.stream().noneMatch(s -> s.contains("HttpOnly") || s.contains("SameSite")));
    }

    @Test
    @DisplayName("logout: vulnerável continua aceitando o cookie antigo (200); segura responde 401")
    void logoutReusoDoCookie() throws Exception {
        repo.reset();
        JsonNode r = get("/api/lab/logout-test");

        assertEquals(200, r.get("vulneravel").get("antesDoLogout").asInt());
        assertEquals(200, r.get("vulneravel").get("depoisDoLogoutComCookieAntigo").asInt());

        assertEquals(200, r.get("seguro").get("antesDoLogout").asInt());
        assertEquals(401, r.get("seguro").get("depoisDoLogoutComCookieAntigo").asInt());
    }
}
