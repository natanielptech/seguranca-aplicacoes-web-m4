package br.com.curso.testes;

import br.com.curso.testes.Models.Order;
import br.com.curso.testes.Models.Product;
import br.com.curso.testes.Models.User;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/** Acesso a dados. Todas as consultas são parametrizadas, exceto {@link #queryUsersBySql}. */
@Repository
public class LabRepository {

    private final JdbcClient jdbc;

    public LabRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static User user(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        return new User(rs.getInt("id"), rs.getString("name"), rs.getString("password"),
                rs.getString("role"), rs.getString("email"));
    }

    private static Order order(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        return new Order(rs.getLong("id"), rs.getLong("user_id"), rs.getString("descricao"), rs.getBigDecimal("valor"));
    }

    public Optional<User> findUserByName(String name) {
        return jdbc.sql("SELECT id, name, password, role, email FROM users WHERE name = ?")
                .param(name).query(LabRepository::user).optional();
    }

    /** ❌ Usado SOMENTE pela versão vulnerável, com SQL montado por concatenação. */
    public List<User> queryUsersBySql(String sql) {
        return jdbc.sql(sql).query(LabRepository::user).list();
    }

    public List<User> listUsers() {
        return jdbc.sql("SELECT id, name, password, role, email FROM users ORDER BY id")
                .query(LabRepository::user).list();
    }

    public Optional<Order> findOrderById(long id) {
        return jdbc.sql("SELECT id, user_id, descricao, valor FROM orders WHERE id = ?")
                .param(id).query(LabRepository::order).optional();
    }

    public Optional<Order> findOrderByIdAndUser(long id, long userId) {
        return jdbc.sql("SELECT id, user_id, descricao, valor FROM orders WHERE id = ? AND user_id = ?")
                .param(id).param(userId).query(LabRepository::order).optional();
    }

    public List<Order> listOrdersByUser(long userId) {
        return jdbc.sql("SELECT id, user_id, descricao, valor FROM orders WHERE user_id = ? ORDER BY id")
                .param(userId).query(LabRepository::order).list();
    }

    public Optional<Product> findProduct(long id) {
        return jdbc.sql("SELECT id, nome, preco FROM products WHERE id = ?")
                .param(id)
                .query((rs, n) -> new Product(rs.getLong("id"), rs.getString("nome"), rs.getBigDecimal("preco")))
                .optional();
    }

    public Order insertOrder(long userId, String descricao, BigDecimal valor) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO orders (user_id, descricao, valor) VALUES (?, ?, ?)")
                .param(userId).param(descricao).param(valor).update(kh, "id");
        long id = kh.getKey().longValue();
        return new Order(id, userId, descricao, valor);
    }

    public void updateEmail(long userId, String email) {
        jdbc.sql("UPDATE users SET email = ? WHERE id = ?").param(email).param(userId).update();
    }

    public void updateRole(long userId, String role) {
        jdbc.sql("UPDATE users SET role = ? WHERE id = ?").param(role).param(userId).update();
    }

    /** Restaura o estado inicial dos dados do laboratório (usado pelos testes e pela interface). */
    public void reset() {
        jdbc.sql("DELETE FROM orders WHERE id >= 200").update();
        jdbc.sql("UPDATE users SET role = 'USER' WHERE name <> 'admin'").update();
        jdbc.sql("UPDATE users SET email = name || '@exemplo.com'").update();
    }
}
