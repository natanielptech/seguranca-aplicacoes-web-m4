package br.com.curso.testes;

import br.com.curso.testes.Models.LoginRequest;
import br.com.curso.testes.Models.Order;
import br.com.curso.testes.Models.PedidoSeguro;
import br.com.curso.testes.Models.PerfilSeguro;
import br.com.curso.testes.Models.Product;
import br.com.curso.testes.Models.User;
import br.com.curso.testes.Models.UserView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ✅ API SEGURA: mesmos endpoints, com as correções que os testes de segurança recomendam:
 * sessão no servidor com ID aleatório (cookie HttpOnly/SameSite), ID novo no login, logout que
 * invalida, mensagens iguais no login, consulta parametrizada, autorização pelo dono e pela função,
 * DTOs sem campos sensíveis, preço sempre do servidor e erros genéricos.
 */
@RestController
@RequestMapping("/seguro")
public class SecureController {

    private static final Logger log = LoggerFactory.getLogger(SecureController.class);
    private static final String ATTR_USER = "usuario";
    private static final String SENHA_FALSA = "senha-falsa-para-tempo-constante";
    private static final int MAX = 100;

    private final LabRepository repo;

    public SecureController(LabRepository repo) {
        this.repo = repo;
    }

    /** O usuário vem da SESSÃO do servidor, nunca de cookie/campo editável pelo cliente. */
    private Optional<UserView> logado(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        return s == null ? Optional.empty() : Optional.ofNullable((UserView) s.getAttribute(ATTR_USER));
    }

    private static ResponseEntity<Map<String, Object>> naoAutenticado() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensagem", "Não autenticado"));
    }

    private static boolean iguais(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------ autenticação

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest req, HttpServletRequest request) {
        if (req.username() == null || req.password() == null
                || req.username().isBlank() || req.username().length() > MAX || req.password().length() > MAX) {
            return ResponseEntity.badRequest().body(Map.of("mensagem", "Requisição inválida"));
        }
        Optional<User> u = repo.findUserByName(req.username());           // ✅ consulta parametrizada
        // ✅ compara SEMPRE (mesmo sem usuário), para tempo e resposta semelhantes
        boolean ok = iguais(u.map(User::password).orElse(SENHA_FALSA), req.password()) && u.isPresent();
        if (!ok) {
            // ✅ mesma resposta para "usuário inexistente" e "senha errada"
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensagem", "Usuário ou senha inválidos"));
        }
        HttpSession antiga = request.getSession(false);
        if (antiga != null) {
            antiga.invalidate();                                           // ✅ evita fixação de sessão
        }
        HttpSession nova = request.getSession(true);                       // ✅ ID novo, aleatório, do servidor
        nova.setAttribute(ATTR_USER, UserView.of(u.get()));
        return ResponseEntity.ok(Map.of("mensagem", "Login realizado com sucesso", "usuario", UserView.of(u.get())));
    }

    @PostMapping("/auth/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        HttpSession s = request.getSession(false);
        if (s != null) {
            s.invalidate();                                                // ✅ a sessão morre NO SERVIDOR
        }
        return Map.of("mensagem", "Logout realizado");
    }

    // ----------------------------------------------------------------------- pedidos

    @GetMapping("/pedidos")
    public ResponseEntity<?> meusPedidos(HttpServletRequest request) {
        Optional<UserView> u = logado(request);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        return ResponseEntity.ok(repo.listOrdersByUser(u.get().id()));
    }

    @GetMapping("/pedidos/{id}")
    public ResponseEntity<?> pedido(@PathVariable long id, HttpServletRequest request) {
        Optional<UserView> u = logado(request);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        // ✅ filtra pelo DONO. Pedido de outro usuário responde 404 (não revela que existe).
        Optional<Order> o = repo.findOrderByIdAndUser(id, u.get().id());
        if (o.isEmpty()) {
            log.warn("Acesso negado ao pedido {} pelo usuário {}", id, u.get().name());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensagem", "Pedido não encontrado"));
        }
        return ResponseEntity.ok(o.get());
    }

    @PostMapping("/pedidos")
    public ResponseEntity<?> criarPedido(@RequestBody PedidoSeguro req, HttpServletRequest request) {
        Optional<UserView> u = logado(request);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        if (req.produtoId() == null || req.quantidade() == null || req.quantidade() < 1 || req.quantidade() > 10) {
            return ResponseEntity.badRequest().body(Map.of("mensagem", "Requisição inválida"));  // ✅ valida
        }
        Optional<Product> p = repo.findProduct(req.produtoId());
        if (p.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensagem", "Produto não encontrado"));
        }
        // ✅ o PREÇO vem do banco. Se o cliente enviar "preco", o campo é simplesmente ignorado.
        BigDecimal valor = p.get().preco().multiply(BigDecimal.valueOf(req.quantidade()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(repo.insertOrder(u.get().id(), p.get().nome(), valor));
    }

    // ------------------------------------------------------------------------ perfil

    @PutMapping("/perfil")
    public ResponseEntity<?> perfil(@RequestBody PerfilSeguro req, HttpServletRequest request) {
        Optional<UserView> u = logado(request);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        if (req.email() == null || !req.email().contains("@") || req.email().length() > MAX) {
            return ResponseEntity.badRequest().body(Map.of("mensagem", "Requisição inválida"));
        }
        repo.updateEmail(u.get().id(), req.email());   // ✅ "role" nunca é tocado por este endpoint
        User atual = repo.findUserByName(u.get().name()).orElseThrow();
        return ResponseEntity.ok(Map.of("mensagem", "Perfil atualizado", "usuario", UserView.of(atual)));
    }

    // ------------------------------------------------------------------------- admin

    private ResponseEntity<Map<String, Object>> exigeAdmin(HttpServletRequest request) {
        Optional<UserView> u = logado(request);
        if (u.isEmpty()) {
            return naoAutenticado();
        }
        if (!"ADMIN".equals(u.get().role())) {                              // ✅ função vinda da SESSÃO
            log.warn("Acesso admin negado ao usuário {}", u.get().name());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("mensagem", "Acesso negado"));
        }
        return null;
    }

    @GetMapping("/admin/usuarios")
    public ResponseEntity<?> adminUsuarios(HttpServletRequest request) {
        ResponseEntity<Map<String, Object>> negado = exigeAdmin(request);
        if (negado != null) {
            return negado;
        }
        List<UserView> lista = repo.listUsers().stream().map(UserView::of).toList();   // ✅ sem senhas
        return ResponseEntity.ok(lista);
    }

    @GetMapping("/admin/config")
    public ResponseEntity<?> adminConfig(HttpServletRequest request) {
        ResponseEntity<Map<String, Object>> negado = exigeAdmin(request);
        if (negado != null) {
            return negado;
        }
        return ResponseEntity.ok(Map.of("chaveApi", "chave-secreta-de-laboratorio"));
    }

    // ------------------------------------------------------------------------- erros

    /** ✅ JSON malformado é erro do CLIENTE (400), não do servidor (500), e não detalha o problema. */
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> corpoInvalido() {
        return ResponseEntity.badRequest().body(Map.of("mensagem", "Requisição inválida"));
    }

    /** ✅ O detalhe vai para o LOG do servidor; o cliente recebe uma mensagem genérica. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> erro(Exception e) {
        log.error("Erro inesperado", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("mensagem", "Erro interno. Tente novamente mais tarde."));
    }
}
