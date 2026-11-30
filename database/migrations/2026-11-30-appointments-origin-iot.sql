-- Ejecutar con el cliente mysql en modo batch sobre la base seleccionada.
-- MySQL 8.0.16+ e InnoDB. Procedimiento auxiliar exclusivo de esta migración.
SET NAMES utf8mb4;

DELIMITER $$
CREATE PROCEDURE migrate_20261130_appointments_origin_iot()
SQL SECURITY INVOKER
BEGIN
    DECLARE matches_found INT;
    DECLARE origin_check VARCHAR(64);
    DECLARE definition TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
    DECLARE is_enforced VARCHAR(3);

    IF NOT EXISTS (SELECT 1 FROM information_schema.tables
                   WHERE table_schema = DATABASE() AND table_name = 'appointments' AND engine = 'InnoDB') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Se requiere appointments en InnoDB en la base seleccionada';
    END IF;

    SELECT COUNT(*), MIN(tc.constraint_name), MIN(tc.enforced), MIN(cc.check_clause)
      INTO matches_found, origin_check, is_enforced, definition
      FROM information_schema.table_constraints tc
      JOIN information_schema.check_constraints cc USING (constraint_schema, constraint_name)
     WHERE tc.table_schema = DATABASE() AND tc.table_name = 'appointments'
       AND tc.constraint_type = 'CHECK' AND LOCATE('`origin`', cc.check_clause) > 0;

    IF matches_found <> 1 OR is_enforced <> 'YES'
       OR origin_check NOT IN ('appointments_chk_1', 'ck_appointments_origin') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'CHECK de origin ausente, ambiguo, desactivado o desconocido';
    END IF;

    -- MySQL puede mostrar las comillas de los literales escapadas en CHECK_CLAUSE.
    SET definition = REPLACE(REPLACE(definition, CONCAT(CHAR(92), ''''), ''''), '_utf8mb4''', '''');
    IF definition = '(`origin` in (''RANCHER_REQUEST'',''TECHNICAL_VISIT''))' THEN
        IF origin_check = 'appointments_chk_1' THEN
            ALTER TABLE appointments DROP CHECK appointments_chk_1,
                ADD CONSTRAINT ck_appointments_origin CHECK (origin IN ('RANCHER_REQUEST', 'TECHNICAL_VISIT', 'IOT'));
        ELSE
            ALTER TABLE appointments DROP CHECK ck_appointments_origin,
                ADD CONSTRAINT ck_appointments_origin CHECK (origin IN ('RANCHER_REQUEST', 'TECHNICAL_VISIT', 'IOT'));
        END IF;
    ELSEIF definition <> '(`origin` in (''RANCHER_REQUEST'',''TECHNICAL_VISIT'',''IOT''))' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Definicion de origin inesperada: revisar SHOW CREATE TABLE appointments';
    END IF;
END$$
DELIMITER ;

CALL migrate_20261130_appointments_origin_iot();
DROP PROCEDURE migrate_20261130_appointments_origin_iot;
SHOW CREATE TABLE appointments;
