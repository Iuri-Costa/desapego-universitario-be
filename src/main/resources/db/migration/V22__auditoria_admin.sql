CREATE TABLE auditoria_admin (
    id UUID PRIMARY KEY,
    acao VARCHAR(60) NOT NULL,
    ator_id UUID REFERENCES usuario(id),
    alvo_tipo VARCHAR(40) NOT NULL,
    alvo_id UUID NOT NULL,
    detalhes VARCHAR(1000),
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_auditoria_admin_criado_em ON auditoria_admin (criado_em DESC);
CREATE INDEX idx_auditoria_admin_acao ON auditoria_admin (acao);
CREATE INDEX idx_auditoria_admin_alvo ON auditoria_admin (alvo_tipo, alvo_id);
