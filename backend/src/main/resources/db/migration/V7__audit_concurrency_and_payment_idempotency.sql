ALTER TABLE auditoria_blenkir
    ADD COLUMN IF NOT EXISTS valor_anterior VARCHAR(4000),
    ADD COLUMN IF NOT EXISTS valor_nuevo VARCHAR(4000),
    ADD COLUMN IF NOT EXISTS autorizado_por VARCHAR(80),
    ADD COLUMN IF NOT EXISTS resultado VARCHAR(20);

UPDATE auditoria_blenkir
SET resultado = 'HISTORICO'
WHERE resultado IS NULL;

ALTER TABLE auditoria_blenkir
    ALTER COLUMN resultado SET DEFAULT 'EXITOSO',
    ALTER COLUMN resultado SET NOT NULL;

ALTER TABLE estudiantes
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE matriculas_curso
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE calificaciones
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE logros_competencias_blenkir
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE horarios_clases
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE cuentas_por_cobrar
    ADD COLUMN IF NOT EXISTS version BIGINT;
UPDATE cuentas_por_cobrar SET version = 0 WHERE version IS NULL;
ALTER TABLE cuentas_por_cobrar ALTER COLUMN version SET DEFAULT 0;
ALTER TABLE cuentas_por_cobrar ALTER COLUMN version SET NOT NULL;

ALTER TABLE pagos_blenkir
    ADD COLUMN IF NOT EXISTS clave_idempotencia VARCHAR(80);
CREATE UNIQUE INDEX IF NOT EXISTS ux_pagos_clave_idempotencia
    ON pagos_blenkir(clave_idempotencia)
    WHERE clave_idempotencia IS NOT NULL;

DO $$
DECLARE unique_constraint RECORD;
BEGIN
    FOR unique_constraint IN
        SELECT con.conname
        FROM pg_constraint con
        JOIN pg_class tab ON tab.oid = con.conrelid
        JOIN pg_namespace ns ON ns.oid = tab.relnamespace
        JOIN unnest(con.conkey) key(attnum) ON TRUE
        JOIN pg_attribute col ON col.attrelid = tab.oid AND col.attnum = key.attnum
        WHERE con.contype = 'u'
          AND ns.nspname = current_schema()
          AND tab.relname = 'movimientos_caja_blenkir'
          AND col.attname = 'pago_id'
          AND cardinality(con.conkey) = 1
    LOOP
        EXECUTE format('ALTER TABLE movimientos_caja_blenkir DROP CONSTRAINT %I', unique_constraint.conname);
    END LOOP;
END $$;
