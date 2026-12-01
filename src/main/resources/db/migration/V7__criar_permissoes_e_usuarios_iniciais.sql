-- Checkpoint 3 (aulas 11 e 12): permissões de acesso e usuários iniciais.
-- Cada papel (JOGADOR, TREINADOR, ADMINISTRADOR) recebe um conjunto de permissões. As permissões viram
-- "authorities" no token JWT e são conferidas com @PreAuthorize nos controllers.

CREATE TABLE permissao (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    codigo        VARCHAR(50)  NOT NULL,
    descricao     VARCHAR(255) NOT NULL,
    criado_em     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    atualizado_em DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_permissao PRIMARY KEY (id),
    CONSTRAINT uk_permissao_codigo UNIQUE (codigo),
    CONSTRAINT ck_permissao_codigo CHECK (codigo LIKE 'ROLE\_%')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE papel_permissao (
    papel_id     BIGINT NOT NULL,
    permissao_id BIGINT NOT NULL,
    CONSTRAINT pk_papel_permissao PRIMARY KEY (papel_id, permissao_id),
    CONSTRAINT fk_papel_permissao_papel FOREIGN KEY (papel_id) REFERENCES papel (id) ON DELETE CASCADE,
    CONSTRAINT fk_papel_permissao_permissao FOREIGN KEY (permissao_id) REFERENCES permissao (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

INSERT INTO permissao (codigo, descricao) VALUES
    ('ROLE_PESQUISAR_CATALOGO', 'Consultar grupos musculares, exercícios, recompensas, conquistas e papéis'),
    ('ROLE_CADASTRAR_CATALOGO', 'Cadastrar, editar, ativar e desativar itens do catálogo'),
    ('ROLE_REMOVER_CATALOGO', 'Excluir itens do catálogo'),
    ('ROLE_PESQUISAR_USUARIO', 'Listar e consultar qualquer usuário'),
    ('ROLE_CADASTRAR_USUARIO', 'Cadastrar usuários com qualquer papel e editar, ativar ou desativar contas de outras pessoas'),
    ('ROLE_REMOVER_USUARIO', 'Excluir contas de outras pessoas'),
    ('ROLE_PESQUISAR_TREINO', 'Consultar sessões, séries, recordes, personagem e jornada'),
    ('ROLE_REGISTRAR_TREINO', 'Iniciar, finalizar, cancelar e excluir sessões, registrar séries e manter o personagem'),
    ('ROLE_PESQUISAR_PLANO', 'Consultar planos de treino'),
    ('ROLE_CADASTRAR_PLANO', 'Criar, editar, ativar e desativar planos de treino'),
    ('ROLE_REMOVER_PLANO', 'Excluir planos de treino'),
    ('ROLE_ACOMPANHAR_JOGADORES', 'Consultar os dados de qualquer jogador e montar planos de treino para ele'),
    ('ROLE_MODERAR_JOGADORES', 'Registrar ou corrigir sessões, séries e personagem de qualquer jogador');

-- JOGADOR: cuida apenas dos próprios dados (a posse é conferida no @PreAuthorize).
INSERT INTO papel_permissao (papel_id, permissao_id)
SELECT pa.id, pe.id FROM papel pa, permissao pe
WHERE pa.nome = 'JOGADOR' AND pe.codigo IN (
    'ROLE_PESQUISAR_CATALOGO',
    'ROLE_PESQUISAR_TREINO', 'ROLE_REGISTRAR_TREINO',
    'ROLE_PESQUISAR_PLANO', 'ROLE_CADASTRAR_PLANO', 'ROLE_REMOVER_PLANO');

-- TREINADOR: tudo do jogador, mais consultar usuários e acompanhar (ver dados e montar planos de) jogadores.
INSERT INTO papel_permissao (papel_id, permissao_id)
SELECT pa.id, pe.id FROM papel pa, permissao pe
WHERE pa.nome = 'TREINADOR' AND pe.codigo IN (
    'ROLE_PESQUISAR_CATALOGO',
    'ROLE_PESQUISAR_USUARIO',
    'ROLE_PESQUISAR_TREINO', 'ROLE_REGISTRAR_TREINO',
    'ROLE_PESQUISAR_PLANO', 'ROLE_CADASTRAR_PLANO', 'ROLE_REMOVER_PLANO',
    'ROLE_ACOMPANHAR_JOGADORES');

-- ADMINISTRADOR: todas as permissões.
INSERT INTO papel_permissao (papel_id, permissao_id)
SELECT pa.id, pe.id FROM papel pa, permissao pe
WHERE pa.nome = 'ADMINISTRADOR';

-- Usuários iniciais para desenvolvimento e testes. Hash BCrypt gerado com GeradorDeSenha (custo 10).
-- Senhas: admin123, treinador123 e jogador123. Troque-as antes de publicar a API.
INSERT INTO usuario (nome, email, senha_hash) VALUES
    ('Administrador', 'admin@ironquest.dev', '$2a$10$dx2Zg94vmxYs7W8aKfJEueOYKyctDUKiYup80xIVVA/yTL8uBdwlu'),
    ('Treinador Demo', 'treinador@ironquest.dev', '$2a$10$K8rIK3QbG.XTNCWf.y.7/.coqyB9Vi9tlQQutqqaqRRgbCs7GMwJq'),
    ('Jogador Demo', 'jogador@ironquest.dev', '$2a$10$.qTTLcqAcLk00lnldmS69u8ddr2n.H4UrgIK65j8IWb18NUA2Z2JC');

INSERT INTO usuario_papel (usuario_id, papel_id)
SELECT u.id, p.id FROM usuario u, papel p
WHERE (u.email = 'admin@ironquest.dev' AND p.nome = 'ADMINISTRADOR')
   OR (u.email = 'treinador@ironquest.dev' AND p.nome = 'TREINADOR')
   OR (u.email = 'jogador@ironquest.dev' AND p.nome = 'JOGADOR');
