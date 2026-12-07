-- O projeto passou a se chamar Forja. As migrações já aplicadas (V1 a V8) não podem ser alteradas, porque o
-- Flyway confere o checksum de cada uma; por isso a troca do domínio dos e-mails iniciais é feita nesta versão.
-- Senhas inalteradas: admin123, treinador123 e jogador123.

UPDATE usuario
SET email = REPLACE(email, '@ironquest.dev', '@forja.dev')
WHERE email IN ('admin@ironquest.dev', 'treinador@ironquest.dev', 'jogador@ironquest.dev');
