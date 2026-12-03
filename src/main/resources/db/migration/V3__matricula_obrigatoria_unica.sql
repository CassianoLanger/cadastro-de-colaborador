-- RN012: não altera os registros existentes; restrições falham se houver dados incompatíveis.
ALTER TABLE colaborador
    ALTER COLUMN matricula SET NOT NULL;

ALTER TABLE colaborador
    ADD CONSTRAINT colaborador_matricula_nao_branca_check
        CHECK (matricula ~ '[^[:space:]]');

ALTER TABLE colaborador
    ADD CONSTRAINT colaborador_matricula_unique UNIQUE (matricula);
