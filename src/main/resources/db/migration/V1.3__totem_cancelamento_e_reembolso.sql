-- Foto exibida no totem (RF-02)
ALTER TABLE produtos ADD COLUMN imagem_url VARCHAR(255);

-- "Comer aqui" ou "Levar" (RN-29). Nulo apenas em pedidos anteriores a esta migration.
ALTER TABLE pedidos ADD COLUMN tipo_consumo VARCHAR(20)
    CHECK (tipo_consumo IN ('COMER_AQUI', 'LEVAR'));

-- Motivo e responsável pelo cancelamento (RN-55). Sem responsável quando o totem é abandonado.
ALTER TABLE pedidos ADD COLUMN motivo_cancelamento VARCHAR(255);
ALTER TABLE pedidos ADD COLUMN cancelado_por BIGINT REFERENCES funcionarios(id);

-- Controle de concorrência entre pagamento e cancelamento
ALTER TABLE pedidos ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;

-- Reembolso simulado (D-05)
ALTER TABLE pagamentos DROP CONSTRAINT pagamentos_status_check;
ALTER TABLE pagamentos ADD CONSTRAINT pagamentos_status_check
    CHECK (status IN ('PENDENTE', 'APROVADO', 'RECUSADO', 'REEMBOLSADO'));
