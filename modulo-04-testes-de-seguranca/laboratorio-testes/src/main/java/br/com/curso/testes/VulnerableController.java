package br.com.curso.testes;

import br.com.curso.testes.Models.LoginRequest;
import br.com.curso.testes.Models.Order;
import br.com.curso.testes.Models.PedidoVulneravel;
import br.com.curso.testes.Models.PerfilVulneravel;
import br.com.curso.testes.Models.Product;
import br.com.curso.testes.Models.User;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ❌ API VULNERÁVEL (didática). Cada método traz o "defeito" que um teste de segurança encontra:
 *
 * <ul>
 *   <li>login: enumeração de usuários (404 x 401), SQL concatenado (erro 500), senha na resposta;</li>
 *   <li>sessão: cookie PREVISÍVEL (sessao=maria), sem HttpOnly/Secure/SameSite, logout sem efeito
 *       no servidor, "perfil" em cookie editável;</li>
 *   <li>pedidos: IDOR; preço vindo do cliente; sem validação de quantidade;</li>
 *   <li>admin: sem checagem de função (/usuarios) e checagem em cookie editável (/config);</li>
 *   <li>perfil: mass assignment ("role");</li>
 *   <li>erros: stack trace e mensagem do banco devolvidos ao cliente.</li>
 * </ul>
 */
@RestController
@RequestMapping("/vulneravel")
public class VulnerableController {

    private final LabRepository repo;

    public VulnerableController(LabRepository repo) {
        this.repo = repo;
    }

    /** ❌ "Autenticação": o valor do cookie É o nome do usuário. Qualquer um forja. */
    private Optional<User> logado(String sessao) {
        return sessao == null ? Optional.empty() : repo.findUserByName(sessao);
    }

    private static ResponseEntity<Map<String, Object>> naoAutenticado() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensagem", "Não autenticado"));
    }

    // ------------------------------------------------------------------ autenticação

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest req) {
        Map<String, Object> body = new LinkedHashMap<>();
        String sql = "SELECT id, name, password, role, email FROM users WHERE name = '"
                + req.username() + "'";                                   // ❌ concatenação
        body.put("sqlExecutado", sql);                                      // ❌ vaza o SQL
        List<User> encontrados;
        try {
            encontrados = repo.queryUsersBySql(sql);
        } catch (DataAccessException e) {
            body.put("mensagem", "Erro de banco de dados");
            body.put("erroDoBanco", e.getMostSpecificCause().getMessage()); // ❌ vaza o erro
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
        if (encontrados.isEmpty()) {
            body.put("mensagem", "Usuário não encontrado");                 // ❌ enumeração de usuários
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
        }
        User u = encontrados.getFirst();
        if (!u.password().equals(req.password())) {
            body.put("mensagem", "Senha incorreta");                        // ❌ confirma que o usuário existe
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }
        body.put("mensagem", "Login realizado com sucesso");
        body.put("usuario", u);                                             // ❌ devolve a senha também
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, ResponseCookie.from("sessao", u.name()).path("/").build().toString())
                .header(HttpHeaders.SET_COOKIE, ResponseCookie.from("perfil", u.role()).path("/").build().toString())
                .body(body);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Map<String, Object>> logout() {
        // ❌ Só pede ao NAVEGADOR para apagar os cookies. Nada é invalidado no servidor:
        //    quem copiou "sessao=maria" continua autenticado.
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, ResponseCookie.from("sessao", "").path("/").maxAge(0).build().toString())
                .header(HttpHeaders.SET_COOKIE, ResponseCookie.from("perfil", "").path("/").maxAge(0).build().toString())
                .body(Map.of("mensagem", "Logout realizado"));
    }

    // ----------------------------------------------------------------------- pedidos

    @GetMapping("/pedidos")
    public ResponseEntity<?> meusPedidos(@CookieValue(value = "sessao", required = false) String sessao) {
        Optional<User> u = logado(sessao);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        return ResponseEntity.ok(repo.listOrdersByUser(u.get().id()));
    }

    @GetMapping("/pedidos/{id}")
    public ResponseEntity<?> pedido(@PathVariable long id,
                                    @CookieValue(value = "sessao", required = false) String sessao) {
        if (logado(sessao).isEmpty()) {
            return naoAutenticado();
        }
        // ❌ IDOR: busca por id, sem verificar se o pedido pertence ao usuário
        return repo.findOrderById(id).<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensagem", "Pedido não encontrado")));
    }

    @PostMapping("/pedidos")
    public ResponseEntity<?> criarPedido(@RequestBody PedidoVulneravel req,
                                         @CookieValue(value = "sessao", required = false) String sessao) {
        Optional<User> u = logado(sessao);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        int qtd = req.quantidade() == null ? 1 : req.quantidade();            // ❌ sem validação (aceita -5)
        BigDecimal preco = req.preco();                                      // ❌ preço vindo do CLIENTE
        String descricao = req.produtoId() == null ? "Produto" :
                repo.findProduct(req.produtoId()).map(Product::nome).orElse("Produto #" + req.produtoId());
        Order o = repo.insertOrder(u.get().id(), descricao, preco.multiply(BigDecimal.valueOf(qtd)));
        return ResponseEntity.status(HttpStatus.CREATED).body(o);
    }

    // ------------------------------------------------------------------------ perfil

    @PutMapping("/perfil")
    public ResponseEntity<?> perfil(@RequestBody PerfilVulneravel req,
                                    @CookieValue(value = "sessao", required = false) String sessao) {
        Optional<User> u = logado(sessao);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        if (req.email() != null) {
            repo.updateEmail(u.get().id(), req.email());
        }
        if (req.role() != null) {
            repo.updateRole(u.get().id(), req.role());                       // ❌ mass assignment
        }
        return ResponseEntity.ok(Map.of("mensagem", "Perfil atualizado",
                "usuario", repo.findUserByName(u.get().name()).orElseThrow()));
    }

    // ------------------------------------------------------------------------- admin

    @GetMapping("/admin/usuarios")
    public ResponseEntity<?> adminUsuarios(@CookieValue(value = "sessao", required = false) String sessao) {
        if (logado(sessao).isEmpty()) {
            return naoAutenticado();
        }
        return ResponseEntity.ok(repo.listUsers());   // ❌ nenhuma checagem de FUNÇÃO (e ainda traz as senhas)
    }

    @GetMapping("/admin/config")
    public ResponseEntity<?> adminConfig(@CookieValue(value = "sessao", required = false) String sessao,
                                         @CookieValue(value = "perfil", required = false) String perfil) {
        if (logado(sessao).isEmpty()) {
            return naoAutenticado();
        }
        if (!"ADMIN".equals(perfil)) {                                       // ❌ perfil lido de COOKIE editável
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("mensagem", "Acesso negado"));
        }
        return ResponseEntity.ok(Map.of("chaveApi", "chave-secreta-de-laboratorio"));
    }

    // ------------------------------------------------------------------------- erros

    /** ❌ Devolve exceção e pilha ao cliente: ajuda o atacante a mapear a aplicação. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> erro(Exception e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mensagem", "Erro interno");
        body.put("excecao", e.toString());
        body.put("stacktrace", Arrays.stream(e.getStackTrace()).limit(5).map(StackTraceElement::toString).toList());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}
