-- Conta local de teste: Atendente + Caixa + Estoquista
-- E-mail: operacao@casa.com
-- Senha: Operacao123!

INSERT INTO usuario (
  nome, email, senha_hash, perfil, ativo, restaurante_id, convite_pendente,
  inativado_pelo_admin, inativado_pelo_restaurante
)
SELECT
  'Operacao Tres Cargos',
  'operacao@casa.com',
  '$2b$12$gUQjmLzzWFB8PFBJDUmiGee7Tdbk9Co2quO.GudeIkqLDdbke2Rd2',
  'USUARIO',
  TRUE,
  1,
  FALSE,
  FALSE,
  FALSE
WHERE NOT EXISTS (
  SELECT 1 FROM usuario WHERE lower(email) = 'operacao@casa.com'
);

WITH u AS (
  SELECT id FROM usuario WHERE lower(email) = 'operacao@casa.com'
),
linhas AS (
  SELECT * FROM (VALUES
    ('CARDAPIO_LER', 3::bigint),
    ('COMANDA_ABRIR', 3::bigint),
    ('COMANDA_LER', 3::bigint),
    ('PEDIDO_LANCAR', 3::bigint),
    ('PEDIDO_LER', 3::bigint),
    ('COMANDA_FECHAR', 2::bigint),
    ('PEDIDO_CANCELAR', 2::bigint),
    ('PEDIDO_EDITAR', 2::bigint),
    ('CARDAPIO_ESCREVER', 4::bigint),
    ('CUSTO_LER', 4::bigint)
  ) AS t(authority, cargo_origem_id)
)
INSERT INTO usuario_restaurante_funcao (
  usuario_id, restaurante_id, authority, atribuido_em, cargo_origem_id
)
SELECT u.id, 1, l.authority, NOW(), l.cargo_origem_id
FROM u
CROSS JOIN linhas l
WHERE NOT EXISTS (
  SELECT 1
  FROM usuario_restaurante_funcao f
  WHERE f.usuario_id = u.id
    AND f.restaurante_id = 1
    AND f.authority = l.authority
);

SELECT u.id, u.nome, u.email, u.perfil, array_agg(DISTINCT c.nome ORDER BY c.nome) AS cargos
FROM usuario u
LEFT JOIN usuario_restaurante_funcao f ON f.usuario_id = u.id
LEFT JOIN cargo_rede c ON c.id = f.cargo_origem_id
WHERE lower(u.email) = 'operacao@casa.com'
GROUP BY u.id, u.nome, u.email, u.perfil;
