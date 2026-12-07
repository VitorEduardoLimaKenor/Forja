-- Checkpoint 3 (aula 14, logout): instante a partir do qual os refresh tokens do usuário deixam de valer.
-- O logout preenche a coluna; um refresh token emitido antes desse instante é recusado na renovação.
ALTER TABLE usuario ADD COLUMN tokens_revogados_em DATETIME(6) NULL AFTER ativo;
