package br.com.curso.testes;

import java.math.BigDecimal;

/** Objetos de domínio e de entrada/saída compartilhados pelas duas versões da API. */
public final class Models {

    private Models() {
    }

    public record User(long id, String name, String password, String role, String email) {
    }

    /** Visão pública de um usuário: NUNCA inclui a senha. */
    public record UserView(long id, String name, String role, String email) {
        public static UserView of(User u) {
            return new UserView(u.id(), u.name(), u.role(), u.email());
        }
    }

    public record Order(long id, long userId, String descricao, BigDecimal valor) {
    }

    public record Product(long id, String nome, BigDecimal preco) {
    }

    public record LoginRequest(String username, String password) {
    }

    /** ❌ Versão vulnerável: aceita "role" e "preco" vindos do cliente. */
    public record PerfilVulneravel(String email, String role) {
    }

    public record PedidoVulneravel(Long produtoId, Integer quantidade, BigDecimal preco) {
    }

    /** ✅ Versão segura: só os campos que o cliente PODE definir. */
    public record PerfilSeguro(String email) {
    }

    public record PedidoSeguro(Long produtoId, Integer quantidade) {
    }
}
