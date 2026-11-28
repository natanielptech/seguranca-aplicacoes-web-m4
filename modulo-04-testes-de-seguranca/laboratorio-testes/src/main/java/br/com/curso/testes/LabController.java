package br.com.curso.testes;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Rotas AUXILIARES do laboratório (não fazem parte das APIs a serem testadas).
 *
 * <p>Alguns testes precisam de coisas que o JavaScript do navegador NÃO consegue: ler o
 * {@code Set-Cookie} e reaproveitar um cookie HttpOnly. Por isso estas rotas usam um cliente HTTP
 * de verdade, no servidor, para chamar as próprias APIs, como faria o {@code curl} ou o proxy.
 */
@RestController
@RequestMapping("/api/lab")
public class LabController {

    private static final String JSON = "application/json";
    private final LabRepository repo;
    private final HttpClient http = HttpClient.newHttpClient();

    public LabController(LabRepository repo) {
        this.repo = repo;
    }

    /** Restaura os dados iniciais (remove pedidos criados, devolve perfis ao normal). */
    @PostMapping("/reset")
    public Map<String, Object> reset() {
        repo.reset();
        return Map.of("mensagem", "Dados do laboratório restaurados");
    }

    /** Faz login como maria em cada versão e devolve os cabeçalhos Set-Cookie recebidos. */
    @GetMapping("/cookies")
    public Map<String, Object> cookies() throws Exception {
        String base = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Map<String, Object> out = new LinkedHashMap<>();
        for (String versao : List.of("vulneravel", "seguro")) {
            HttpResponse<String> r = enviar(base, "POST", "/" + versao + "/auth/login", null,
                    "{\"username\":\"maria\",\"password\":\"abc123\"}");
            out.put(versao, r.headers().allValues("Set-Cookie"));
        }
        return out;
    }

    /**
     * Teste J: o logout invalida a sessão no servidor? Copia o cookie, faz logout e REUSA o cookie
     * antigo, exatamente como se faria no proxy ou com curl.
     */
    @GetMapping("/logout-test")
    public Map<String, Object> logoutTest() throws Exception {
        String base = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Map<String, Object> out = new LinkedHashMap<>();
        for (String versao : List.of("vulneravel", "seguro")) {
            HttpResponse<String> login = enviar(base, "POST", "/" + versao + "/auth/login", null,
                    "{\"username\":\"maria\",\"password\":\"abc123\"}");
            String cookie = cookieHeader(login);
            int antes = enviar(base, "GET", "/" + versao + "/pedidos/100", cookie, null).statusCode();
            enviar(base, "POST", "/" + versao + "/auth/logout", cookie, null);
            int depois = enviar(base, "GET", "/" + versao + "/pedidos/100", cookie, null).statusCode();
            out.put(versao, Map.of("antesDoLogout", antes, "depoisDoLogoutComCookieAntigo", depois));
        }
        return out;
    }

    private HttpResponse<String> enviar(String base, String metodo, String caminho, String cookie, String corpo)
            throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + caminho));
        if (corpo != null) {
            b.header("Content-Type", JSON).method(metodo, HttpRequest.BodyPublishers.ofString(corpo));
        } else {
            b.method(metodo, HttpRequest.BodyPublishers.noBody());
        }
        if (cookie != null && !cookie.isBlank()) {
            b.header("Cookie", cookie);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    /** Monta o cabeçalho Cookie a partir dos Set-Cookie (nome=valor de cada um). */
    private static String cookieHeader(HttpResponse<String> r) {
        List<String> pares = new ArrayList<>();
        for (String sc : r.headers().allValues("Set-Cookie")) {
            pares.add(sc.split(";", 2)[0]);
        }
        return String.join("; ", pares);
    }
}
