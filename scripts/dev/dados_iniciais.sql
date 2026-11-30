-- Dados fictícios de desenvolvimento. Pode ser executado mais de uma vez.
BEGIN;

-- Categorias (D-07)

INSERT INTO categorias (nome)
VALUES
    ('Salgados'),
    ('Sanduíches'),
    ('Doces'),
    ('Cafés'),
    ('Sucos'),
    ('Chás')
ON CONFLICT (nome) DO NOTHING;

-- Converte os dados da versão anterior deste script

UPDATE produtos SET nome = 'Pão de queijo' WHERE nome = 'Porção de pão de queijo';
UPDATE produtos SET nome = 'Bolo de cenoura' WHERE nome = 'Fatia de bolo de cenoura';

UPDATE produtos p
SET categoria_id = nova.id
FROM categorias antiga, categorias nova
WHERE p.categoria_id = antiga.id
  AND antiga.nome IN ('Salgados e lanches', 'Pães', 'Bebidas')
  AND nova.nome = CASE
      WHEN p.nome = 'Misto quente' THEN 'Sanduíches'
      WHEN p.nome = 'Suco de laranja' THEN 'Sucos'
      WHEN antiga.nome = 'Bebidas' THEN 'Cafés'
      ELSE 'Salgados'
  END;

DELETE FROM categorias c
WHERE c.nome IN ('Salgados e lanches', 'Pães', 'Bebidas')
  AND NOT EXISTS (SELECT 1 FROM produtos p WHERE p.categoria_id = c.id);

-- Produtos

CREATE TEMP TABLE produtos_iniciais (
    categoria TEXT, nome TEXT, descricao TEXT, preco NUMERIC(12,2),
    controla_estoque BOOLEAN, estoque_minimo INTEGER, imagem_url TEXT
) ON COMMIT DROP;

INSERT INTO produtos_iniciais VALUES
    ('Salgados', 'Pão de queijo', 'Porção com 6 unidades', 12.90, TRUE, 5, '/img/produtos/pao-de-queijo.jpg'),
    ('Salgados', 'Croissant misto', 'Presunto e queijo, servido quente', 16.90, TRUE, 5, '/img/produtos/croissant-misto.jpg'),
    ('Salgados', 'Coxinha de frango', 'Massa de batata com frango desfiado', 8.90, TRUE, 10, '/img/produtos/coxinha-de-frango.jpg'),
    ('Sanduíches', 'Wrap de frango', 'Frango grelhado, alface e cenoura', 22.90, TRUE, 5, '/img/produtos/wrap-de-frango.jpg'),
    ('Sanduíches', 'Natural de frango', 'Pão integral, frango, cenoura e alface', 18.90, TRUE, 5, '/img/produtos/natural-de-frango.jpg'),
    ('Sanduíches', 'Misto quente', 'Presunto e queijo na chapa', 10.90, TRUE, 5, '/img/produtos/misto-quente.jpg'),
    ('Doces', 'Bolo de cenoura', 'Fatia com cobertura de chocolate', 9.90, TRUE, 5, '/img/produtos/bolo-de-cenoura.jpg'),
    ('Doces', 'Brownie', 'Chocolate meio amargo', 10.90, TRUE, 5, '/img/produtos/brownie.jpg'),
    ('Doces', 'Brigadeiro', 'Unidade', 3.90, TRUE, 10, '/img/produtos/brigadeiro.jpg'),
    ('Doces', 'Sonho de creme', 'Recheado com creme de baunilha', 7.90, TRUE, 5, '/img/produtos/sonho-de-creme.jpg'),
    ('Cafés', 'Café expresso', '50 ml', 5.00, FALSE, 0, '/img/produtos/cafe-expresso.jpg'),
    ('Cafés', 'Café com leite', '200 ml', 6.90, FALSE, 0, '/img/produtos/cafe-com-leite.jpg'),
    ('Cafés', 'Cappuccino', 'Sem açúcar · 200 ml', 11.90, FALSE, 0, '/img/produtos/cappuccino.jpg'),
    ('Sucos', 'Suco de laranja', 'Natural · 300 ml', 13.90, FALSE, 0, '/img/produtos/suco-de-laranja.jpg'),
    ('Sucos', 'Suco de limão', 'Natural · 300 ml', 11.90, FALSE, 0, '/img/produtos/suco-de-limao.jpg'),
    ('Chás', 'Chá de camomila', 'Quente · 200 ml', 7.90, FALSE, 0, '/img/produtos/cha-de-camomila.jpg'),
    ('Chás', 'Chá de hibisco', 'Gelado, com limão e hortelã · 300 ml', 10.90, FALSE, 0, '/img/produtos/cha-de-hibisco.jpg');

INSERT INTO produtos (
    categoria_id, nome, descricao, preco,
    controla_estoque, estoque_minimo, imagem_url
)
SELECT c.id, i.nome, i.descricao, i.preco,
       i.controla_estoque, i.estoque_minimo, i.imagem_url
FROM produtos_iniciais i
JOIN categorias c ON c.nome = i.categoria
WHERE NOT EXISTS (SELECT 1 FROM produtos p WHERE p.nome = i.nome);

-- Completa descrição e foto de produtos já cadastrados
UPDATE produtos p
SET descricao = COALESCE(p.descricao, i.descricao),
    imagem_url = COALESCE(p.imagem_url, i.imagem_url)
FROM produtos_iniciais i
WHERE i.nome = p.nome;

-- Foto dos pães que vieram da versão anterior deste script
UPDATE produtos p
SET imagem_url = f.imagem_url
FROM (VALUES
    ('Pão francês', '/img/produtos/pao-frances.jpg'),
    ('Pão na chapa', '/img/produtos/pao-na-chapa.jpg'),
    ('Pão de batata', '/img/produtos/pao-de-batata.jpg'),
    ('Pão doce', '/img/produtos/pao-doce.jpg')
) AS f(nome, imagem_url)
WHERE p.nome = f.nome
  AND p.imagem_url IS NULL;

-- Estoque inicial

INSERT INTO estoques (produto_id, quantidade)
SELECT p.id, e.quantidade
FROM (VALUES
    ('Pão de queijo', 40),
    ('Croissant misto', 30),
    ('Coxinha de frango', 50),
    ('Wrap de frango', 20),
    ('Natural de frango', 20),
    ('Misto quente', 40),
    ('Bolo de cenoura', 0),
    ('Brownie', 25),
    ('Brigadeiro', 40),
    ('Sonho de creme', 25)
) AS e(nome, quantidade)
JOIN produtos p ON p.nome = e.nome
WHERE p.controla_estoque = TRUE
ON CONFLICT (produto_id) DO NOTHING;

-- Funcionários de demonstração, somente para o ambiente local
-- gerente / gerente123 e atendente / atendente123

INSERT INTO funcionarios (nome, cargo, login, senha_hash, perfil)
VALUES
    ('Gerente Demo', 'Gerente', 'gerente', '$2y$10$HJQX5.WErhIzUsAjsv7rP.FNHRfN8Tf4e0NBzwY2/6UKeiZXIFYuS', 'GERENTE'),
    ('Atendente Demo', 'Atendente', 'atendente', '$2y$10$q6HJs1iVPVVAt4vAsh.1JOAR2U6hSV/MJAYgCjhmjrLdTTaPMTmLi', 'ATENDENTE')
ON CONFLICT (login) DO NOTHING;

COMMIT;
