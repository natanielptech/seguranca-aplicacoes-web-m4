INSERT INTO users (id, name, password, role, email) VALUES (1, 'admin', 'Adm!n#2024', 'ADMIN', 'admin@exemplo.com');
INSERT INTO users (id, name, password, role, email) VALUES (2, 'maria', 'abc123',     'USER',  'maria@exemplo.com');
INSERT INTO users (id, name, password, role, email) VALUES (3, 'joao',  'senha456',   'USER',  'joao@exemplo.com');

INSERT INTO products (id, nome, preco) VALUES (1, 'Camiseta', 59.90);
INSERT INTO products (id, nome, preco) VALUES (2, 'Notebook', 4500.00);
INSERT INTO products (id, nome, preco) VALUES (3, 'Mouse',    80.00);

INSERT INTO orders (id, user_id, descricao, valor) VALUES (100, 2, 'Camiseta', 59.90);
INSERT INTO orders (id, user_id, descricao, valor) VALUES (101, 3, 'Notebook', 4500.00);
INSERT INTO orders (id, user_id, descricao, valor) VALUES (102, 3, 'Mouse',    80.00);
