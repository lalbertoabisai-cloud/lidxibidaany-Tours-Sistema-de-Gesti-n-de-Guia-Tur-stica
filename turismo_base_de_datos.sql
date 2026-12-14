SET client_encoding = 'UTF8';

-- =====================================================================
-- 1. ESQUEMA Y TABLAS
-- =====================================================================
DROP SCHEMA IF EXISTS turismo CASCADE;
CREATE SCHEMA turismo;

BEGIN;

CREATE TABLE turismo.actividad (
    id_actividad  integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre        varchar(100) NOT NULL UNIQUE,
    descripcion   text
);

CREATE TABLE turismo.metodo_pago (
    id_metodo_pago integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre         varchar(50) NOT NULL UNIQUE,
    activo         boolean NOT NULL DEFAULT true
);

CREATE TABLE turismo.condicion_medica (
    id_condicion_medica integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre              varchar(50) NOT NULL UNIQUE
);

CREATE TABLE turismo.municipio (
    id_municipio  integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre        varchar(100) NOT NULL UNIQUE
);

CREATE TABLE turismo.rol (
    id_rol      integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre      varchar(50) NOT NULL UNIQUE,
    descripcion text
);

CREATE TABLE turismo.lugar (
    id_lugar      integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre        varchar(150) NOT NULL,
    id_municipio  integer NOT NULL REFERENCES turismo.municipio (id_municipio),
    descripcion   text,
    CONSTRAINT lugar_municipio_nombre_uq UNIQUE (id_municipio, nombre)
);

CREATE TABLE turismo.ruta (
    id_ruta            integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_actividad       integer NOT NULL REFERENCES turismo.actividad (id_actividad),
    nombre             varchar(100) NOT NULL UNIQUE,
    descripcion        text,
    dificultad         varchar(15) NOT NULL,
    distancia_km       numeric(6,2),
    duracion_horas     numeric(4,1),
    punto_encuentro    varchar(200),
    precio_por_persona numeric(10,2) NOT NULL,
    cupo_maximo        integer NOT NULL,
    activa             boolean NOT NULL DEFAULT true,
    CONSTRAINT ruta_dificultad_check CHECK (dificultad IN ('Fácil', 'Intermedia', 'Difícil')),
    CONSTRAINT ruta_distancia_check  CHECK (distancia_km > 0),
    CONSTRAINT ruta_duracion_check   CHECK (duracion_horas > 0),
    CONSTRAINT ruta_precio_check     CHECK (precio_por_persona >= 0),
    CONSTRAINT ruta_cupo_check       CHECK (cupo_maximo > 0)
);

CREATE TABLE turismo.ruta_lugar (
    id_ruta   integer  NOT NULL REFERENCES turismo.ruta (id_ruta) ON DELETE CASCADE,
    orden     smallint NOT NULL,
    id_lugar  integer  NOT NULL REFERENCES turismo.lugar (id_lugar),
    PRIMARY KEY (id_ruta, orden),
    CONSTRAINT ruta_lugar_orden_check CHECK (orden > 0)
);

CREATE TABLE turismo.persona (
    id_persona       integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre           varchar(50)  NOT NULL,
    apellido_pat     varchar(50)  NOT NULL,
    apellido_mat     varchar(50),
    correo           varchar(150) NOT NULL UNIQUE,
    telefono         varchar(20),
    nombre_usuario   varchar(50)  NOT NULL UNIQUE,
    contrasena_hash  varchar(255) NOT NULL,
    fecha_registro   timestamp    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activo           boolean      NOT NULL DEFAULT true,
    CONSTRAINT persona_correo_minusculas_check CHECK (correo = lower(correo))
);

CREATE TABLE turismo.cliente (
    id_cliente                    integer PRIMARY KEY REFERENCES turismo.persona (id_persona),
    fecha_nacimiento              date NOT NULL,
    peso_kg                       numeric(5,2),
    altura_m                      numeric(3,2),
    contacto_emergencia_nombre    varchar(100),
    contacto_emergencia_telefono  varchar(20),
    CONSTRAINT cliente_nacimiento_check CHECK (fecha_nacimiento BETWEEN DATE '1900-01-01' AND CURRENT_DATE),
    CONSTRAINT cliente_peso_check       CHECK (peso_kg BETWEEN 10 AND 500),
    CONSTRAINT cliente_altura_check     CHECK (altura_m BETWEEN 0.50 AND 2.50),
    CONSTRAINT cliente_contacto_check   CHECK ((contacto_emergencia_nombre IS NULL) = (contacto_emergencia_telefono IS NULL))
);

CREATE TABLE turismo.guia (
    id_guia      integer PRIMARY KEY REFERENCES turismo.persona (id_persona),
    descripcion  text,
    activo       boolean NOT NULL DEFAULT true
);

CREATE TABLE turismo.guia_actividad (
    id_guia       integer NOT NULL REFERENCES turismo.guia (id_guia)           ON DELETE CASCADE,
    id_actividad  integer NOT NULL REFERENCES turismo.actividad (id_actividad) ON DELETE CASCADE,
    PRIMARY KEY (id_guia, id_actividad)
);

CREATE TABLE turismo.cliente_condicion_medica (
    id_cliente_condicion integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cliente           integer NOT NULL REFERENCES turismo.cliente (id_cliente) ON DELETE CASCADE,
    id_condicion_medica  integer NOT NULL REFERENCES turismo.condicion_medica (id_condicion_medica),
    descripcion          text,
    CONSTRAINT ccm_sin_duplicados_uq UNIQUE NULLS NOT DISTINCT (id_cliente, id_condicion_medica, descripcion)
);

CREATE TABLE turismo.persona_rol (
    id_persona  integer NOT NULL REFERENCES turismo.persona (id_persona) ON DELETE CASCADE,
    id_rol      integer NOT NULL REFERENCES turismo.rol     (id_rol)     ON DELETE CASCADE,
    PRIMARY KEY (id_persona, id_rol)
);

CREATE TABLE turismo.salida (
    id_salida     integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_ruta       integer NOT NULL REFERENCES turismo.ruta (id_ruta),
    id_guia       integer REFERENCES turismo.guia (id_guia),
    fecha_salida  date NOT NULL,
    hora_salida   time NOT NULL,
    estado        varchar(15) NOT NULL DEFAULT 'programada',
    CONSTRAINT salida_estado_check CHECK (estado IN ('programada', 'realizada', 'cancelada'))
);

CREATE TABLE turismo.reservacion (
    id_reservacion  integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cliente      integer NOT NULL REFERENCES turismo.cliente (id_cliente),
    id_salida       integer NOT NULL REFERENCES turismo.salida (id_salida),
    num_personas    integer NOT NULL,
    precio_unitario numeric(10,2) NOT NULL,
    estado          varchar(15) NOT NULL DEFAULT 'pendiente',
    fecha_creacion  timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    notas           text,
    CONSTRAINT reservacion_personas_check CHECK (num_personas > 0),
    CONSTRAINT reservacion_precio_check   CHECK (precio_unitario >= 0),
    CONSTRAINT reservacion_estado_check   CHECK (estado IN ('pendiente', 'confirmada', 'cancelada'))
);

CREATE SEQUENCE turismo.pago_referencia_seq;

CREATE TABLE turismo.pago (
    id_pago         integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_reservacion  integer NOT NULL REFERENCES turismo.reservacion (id_reservacion),
    id_metodo_pago  integer NOT NULL REFERENCES turismo.metodo_pago (id_metodo_pago),
    monto           numeric(10,2) NOT NULL,
    referencia      varchar(20) NOT NULL UNIQUE DEFAULT ('LBD-' || lpad(nextval('turismo.pago_referencia_seq')::text, 6, '0')),
    estado          varchar(15) NOT NULL DEFAULT 'pendiente',
    fecha_creacion  timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_pago      timestamp,
    CONSTRAINT pago_monto_check  CHECK (monto > 0),
    CONSTRAINT pago_estado_check CHECK (estado IN ('pendiente', 'pagado', 'rechazado', 'reembolsado')),
    CONSTRAINT pago_estado_fecha_check CHECK (
           (estado IN ('pagado', 'reembolsado') AND fecha_pago IS NOT NULL)
        OR (estado IN ('pendiente', 'rechazado') AND fecha_pago IS NULL)),
    CONSTRAINT pago_fecha_orden_check CHECK (fecha_pago IS NULL OR fecha_pago >= fecha_creacion)
);

ALTER SEQUENCE turismo.pago_referencia_seq OWNED BY turismo.pago.referencia;

CREATE TABLE turismo.comentario (
    id_comentario integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cliente    integer NOT NULL REFERENCES turismo.cliente (id_cliente),
    id_ruta       integer NOT NULL REFERENCES turismo.ruta    (id_ruta),
    contenido     text NOT NULL,
    calificacion  smallint NOT NULL,
    fecha         timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT comentario_calificacion_check CHECK (calificacion BETWEEN 1 AND 5),
    CONSTRAINT comentario_cliente_ruta_uq    UNIQUE (id_cliente, id_ruta)
);

-- TABLA DE AUDITORÍA EXACTA
CREATE TABLE turismo.auditoria (
    id SERIAL PRIMARY KEY,
    tabla VARCHAR(50),
    operacion VARCHAR(10),
    id_registro INTEGER,
    usuario VARCHAR(100),
    fecha TIMESTAMP DEFAULT NOW(),
    detalle TEXT
);

-- =====================================================================
-- 2. VISTAS
-- =====================================================================
CREATE VIEW turismo.vw_reservacion_saldo AS
SELECT r.id_reservacion, r.precio_unitario * r.num_personas AS total,
       COALESCE(SUM(p.monto) FILTER (WHERE p.estado = 'pagado'), 0) AS pagado,
       r.precio_unitario * r.num_personas - COALESCE(SUM(p.monto) FILTER (WHERE p.estado = 'pagado'), 0) AS saldo
FROM turismo.reservacion r LEFT JOIN turismo.pago p ON p.id_reservacion = r.id_reservacion GROUP BY r.id_reservacion;

CREATE VIEW turismo.vw_salida_disponibilidad AS
SELECT s.id_salida, s.id_ruta, s.fecha_salida, s.hora_salida, s.estado, ru.cupo_maximo,
       COALESCE(SUM(re.num_personas) FILTER (WHERE re.estado <> 'cancelada'), 0)::integer AS ocupados,
       ru.cupo_maximo - COALESCE(SUM(re.num_personas) FILTER (WHERE re.estado <> 'cancelada'), 0)::integer AS disponibles
FROM turismo.salida s JOIN turismo.ruta ru ON ru.id_ruta = s.id_ruta LEFT JOIN turismo.reservacion re ON re.id_salida = s.id_salida GROUP BY s.id_salida, ru.cupo_maximo;


-- Función corregida (más simple y segura)
CREATE OR REPLACE FUNCTION turismo.fn_auditoria_generica()
RETURNS TRIGGER AS $$
DECLARE
    v_id INTEGER;
BEGIN
    -- Obtener el ID según la tabla
    IF TG_TABLE_NAME = 'reservacion' THEN
        v_id := COALESCE(NEW.id_reservacion, OLD.id_reservacion);
    ELSIF TG_TABLE_NAME = 'pago' THEN
        v_id := COALESCE(NEW.id_pago, OLD.id_pago);
    ELSIF TG_TABLE_NAME = 'salida' THEN
        v_id := COALESCE(NEW.id_salida, OLD.id_salida);
    ELSE
        v_id := NULL;
    END IF;

    INSERT INTO turismo.auditoria (tabla, operacion, id_registro, usuario, detalle)
    VALUES (
        TG_TABLE_NAME,
        TG_OP,
        v_id,
        current_user,
        TG_OP || ' en ' || TG_TABLE_NAME
    );

    RETURN COALESCE(NEW, OLD);
END;
$$ LANGUAGE plpgsql;

-- Volver a crear los triggers
CREATE TRIGGER trg_auditoria_reservacion
AFTER INSERT OR UPDATE OR DELETE ON turismo.reservacion
FOR EACH ROW EXECUTE FUNCTION turismo.fn_auditoria_generica();

CREATE TRIGGER trg_auditoria_pago
AFTER INSERT OR UPDATE OR DELETE ON turismo.pago
FOR EACH ROW EXECUTE FUNCTION turismo.fn_auditoria_generica();

CREATE TRIGGER trg_auditoria_salida
AFTER INSERT OR UPDATE OR DELETE ON turismo.salida
FOR EACH ROW EXECUTE FUNCTION turismo.fn_auditoria_generica();

CREATE OR REPLACE VIEW turismo.vw_clientes_o_guias AS
SELECT id_persona, nombre, apellido_pat, 'Cliente' AS tipo FROM turismo.persona p JOIN turismo.cliente c ON c.id_cliente = p.id_persona
UNION
SELECT id_persona, nombre, apellido_pat, 'Guía' AS tipo FROM turismo.persona p JOIN turismo.guia g ON g.id_guia = p.id_persona;

CREATE OR REPLACE VIEW turismo.vw_clientes_y_guias AS
SELECT id_persona, nombre, apellido_pat FROM turismo.persona p JOIN turismo.cliente c ON c.id_cliente = p.id_persona
INTERSECT
SELECT id_persona, nombre, apellido_pat FROM turismo.persona p JOIN turismo.guia g ON g.id_guia = p.id_persona;

CREATE OR REPLACE VIEW turismo.vw_solo_clientes AS
SELECT id_persona, nombre, apellido_pat FROM turismo.persona p JOIN turismo.cliente c ON c.id_cliente = p.id_persona
EXCEPT
SELECT id_persona, nombre, apellido_pat FROM turismo.persona p JOIN turismo.guia g ON g.id_guia = p.id_persona;

-- =====================================================================
-- 3. FUNCIONES
-- =====================================================================
CREATE FUNCTION turismo.fn_disponibilidad_salida(p_id_salida integer) RETURNS integer
LANGUAGE plpgsql STABLE AS $$
DECLARE v_cupo integer; v_ocupados integer;
BEGIN
    SELECT ru.cupo_maximo INTO v_cupo FROM turismo.salida s JOIN turismo.ruta ru ON ru.id_ruta = s.id_ruta WHERE s.id_salida = p_id_salida;
    IF NOT FOUND THEN RAISE EXCEPTION 'La salida % no existe', p_id_salida; END IF;
    SELECT COALESCE(SUM(num_personas), 0) INTO v_ocupados FROM turismo.reservacion WHERE id_salida = p_id_salida AND estado <> 'cancelada';
    RETURN v_cupo - v_ocupados;
END; $$;

CREATE FUNCTION turismo.fn_puede_reservar(p_id_cliente integer, p_id_salida integer, p_num_personas integer) RETURNS TABLE (permitido boolean, motivo text)
LANGUAGE plpgsql STABLE AS $$
DECLARE v_estado_salida varchar(15); v_fecha_salida date; v_cupo integer; v_dificultad varchar(15); v_ocupados integer; v_edad integer; v_min_edad integer;
BEGIN
    IF p_num_personas IS NULL OR p_num_personas <= 0 THEN RETURN QUERY SELECT false, 'num_personas debe ser mayor que 0'::text; RETURN; END IF;
    SELECT s.estado, s.fecha_salida, r.cupo_maximo, r.dificultad INTO v_estado_salida, v_fecha_salida, v_cupo, v_dificultad FROM turismo.salida s JOIN turismo.ruta r ON r.id_ruta = s.id_ruta WHERE s.id_salida = p_id_salida;
    IF NOT FOUND THEN RETURN QUERY SELECT false, 'La salida no existe'::text; RETURN; END IF;
    IF v_estado_salida <> 'programada' THEN RETURN QUERY SELECT false, format('La salida está en estado "%s"', v_estado_salida)::text; RETURN; END IF;
    IF v_fecha_salida < CURRENT_DATE THEN RETURN QUERY SELECT false, 'La salida ya pasó'::text; RETURN; END IF;
    SELECT COALESCE(SUM(num_personas), 0) INTO v_ocupados FROM turismo.reservacion WHERE id_salida = p_id_salida AND estado <> 'cancelada';
    IF v_ocupados + p_num_personas > v_cupo THEN RETURN QUERY SELECT false, format('Cupo insuficiente: disponibles % , solicitados %', v_cupo - v_ocupados, p_num_personas)::text; RETURN; END IF;
    IF EXISTS (SELECT 1 FROM turismo.reservacion WHERE id_cliente = p_id_cliente AND id_salida = p_id_salida AND estado <> 'cancelada') THEN RETURN QUERY SELECT false, 'Ya existe una reservación activa de este cliente para esta salida'::text; RETURN; END IF;
    v_min_edad := CASE v_dificultad WHEN 'Fácil' THEN 10 WHEN 'Intermedia' THEN 15 WHEN 'Difícil' THEN 18 ELSE 0 END;
    SELECT DATE_PART('year', AGE(CURRENT_DATE, fecha_nacimiento))::integer INTO v_edad FROM turismo.cliente WHERE id_cliente = p_id_cliente;
    IF v_edad IS NULL THEN RETURN QUERY SELECT false, 'El cliente no existe'::text; RETURN; END IF;
    IF v_edad < v_min_edad THEN RETURN QUERY SELECT false, format('Edad mínima para ruta "%s": % años (cliente tiene %)', v_dificultad, v_min_edad, v_edad)::text; RETURN; END IF;
    RETURN QUERY SELECT true, 'Puede reservar'::text;
END; $$;

-- FUNCIÓN EXTRA PARA LA DEMO (Usada en sp_registrar_pago)
CREATE FUNCTION turismo.fn_saldo_reservacion(p_id_reservacion integer) RETURNS TABLE (total numeric(12,2), pagado numeric(12,2), saldo numeric(12,2), estado_reservacion varchar(15))
LANGUAGE plpgsql STABLE AS $$
BEGIN
    RETURN QUERY
    SELECT (r.precio_unitario * r.num_personas)::numeric(12,2), COALESCE(SUM(p.monto) FILTER (WHERE p.estado = 'pagado'), 0)::numeric(12,2), (r.precio_unitario * r.num_personas - COALESCE(SUM(p.monto) FILTER (WHERE p.estado = 'pagado'), 0))::numeric(12,2), r.estado
    FROM turismo.reservacion r LEFT JOIN turismo.pago p ON p.id_reservacion = r.id_reservacion WHERE r.id_reservacion = p_id_reservacion GROUP BY r.id_reservacion;
    IF NOT FOUND THEN RAISE EXCEPTION 'La reservación % no existe', p_id_reservacion; END IF;
END; $$;

-- FUNCIONES DE TRIGGERS
CREATE FUNCTION turismo.fn_validar_reservacion() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE v_cupo integer; v_estado varchar(15); v_fecha date; v_precio numeric(10,2); v_ocupados integer;
BEGIN
    SELECT ru.cupo_maximo, s.estado, s.fecha_salida, ru.precio_por_persona INTO v_cupo, v_estado, v_fecha, v_precio FROM turismo.salida s JOIN turismo.ruta ru ON ru.id_ruta = s.id_ruta WHERE s.id_salida = NEW.id_salida FOR UPDATE OF s;
    IF NOT FOUND THEN RAISE EXCEPTION 'La salida % no existe', NEW.id_salida; END IF;
    IF TG_OP = 'INSERT' AND NEW.precio_unitario IS NULL THEN NEW.precio_unitario := v_precio; END IF;
    IF NEW.estado = 'cancelada' THEN RETURN NEW; END IF;
    IF v_estado <> 'programada' THEN RAISE EXCEPTION 'La salida % no admite reservaciones (estado: %)', NEW.id_salida, v_estado; END IF;
    IF TG_OP = 'INSERT' AND v_fecha < CURRENT_DATE THEN RAISE EXCEPTION 'La salida % ya pasó', NEW.id_salida; END IF;
    IF EXISTS (SELECT 1 FROM turismo.reservacion WHERE id_cliente = NEW.id_cliente AND id_salida = NEW.id_salida AND estado <> 'cancelada' AND id_reservacion IS DISTINCT FROM NEW.id_reservacion) THEN RAISE EXCEPTION 'El cliente % ya tiene una reservación activa', NEW.id_cliente; END IF;
    SELECT COALESCE(SUM(num_personas), 0) INTO v_ocupados FROM turismo.reservacion WHERE id_salida = NEW.id_salida AND estado <> 'cancelada' AND id_reservacion IS DISTINCT FROM NEW.id_reservacion;
    IF v_ocupados + NEW.num_personas > v_cupo THEN RAISE EXCEPTION 'Cupo excedido: cupo %, ocupados %, solicitados %', v_cupo, v_ocupados, NEW.num_personas; END IF;
    RETURN NEW;
END; $$;

CREATE FUNCTION turismo.fn_validar_pago() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE v_total numeric(12,2); v_pagado numeric(12,2);
BEGIN
    IF NEW.estado = 'pagado' THEN
        SELECT precio_unitario * num_personas INTO v_total FROM turismo.reservacion WHERE id_reservacion = NEW.id_reservacion FOR UPDATE;
        SELECT COALESCE(SUM(monto), 0) INTO v_pagado FROM turismo.pago WHERE id_reservacion = NEW.id_reservacion AND estado = 'pagado' AND id_pago IS DISTINCT FROM NEW.id_pago;
        IF v_pagado + NEW.monto > v_total THEN RAISE EXCEPTION 'El pago excede el total de la reservación %: total %, ya pagado %, nuevo %', NEW.id_reservacion, v_total, v_pagado, NEW.monto; END IF;
    END IF;
    RETURN NEW;
END; $$;

CREATE FUNCTION turismo.fn_cancelar_reservaciones_salida() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.estado = 'cancelada' AND OLD.estado <> 'cancelada' THEN
        UPDATE turismo.reservacion SET estado = 'cancelada' WHERE id_salida = NEW.id_salida AND estado <> 'cancelada';
    END IF;
    RETURN NULL;
END; $$;

-- (Antigua función de auditoría específica reemplazada por fn_auditoria_generica)

-- =====================================================================
-- 4. TRIGGERS
-- =====================================================================
CREATE TRIGGER trg_reservacion_validar BEFORE INSERT OR UPDATE OF id_salida, num_personas, estado, id_cliente ON turismo.reservacion FOR EACH ROW EXECUTE FUNCTION turismo.fn_validar_reservacion();
CREATE TRIGGER trg_pago_validar BEFORE INSERT OR UPDATE OF id_reservacion, monto, estado ON turismo.pago FOR EACH ROW EXECUTE FUNCTION turismo.fn_validar_pago();
CREATE TRIGGER trg_salida_cancelar_reservaciones AFTER UPDATE OF estado ON turismo.salida FOR EACH ROW EXECUTE FUNCTION turismo.fn_cancelar_reservaciones_salida();
-- CREATE TRIGGER trg_auditoria_reservacion ... (reemplazado por la versión genérica)

-- =====================================================================
-- 5. PROCEDIMIENTOS ALMACENADOS
-- =====================================================================
CREATE OR REPLACE PROCEDURE turismo.sp_registrar_pago(p_id_reservacion integer, p_id_metodo_pago integer, p_monto numeric)
LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO turismo.pago (id_reservacion, id_metodo_pago, monto, estado, fecha_pago) VALUES (p_id_reservacion, p_id_metodo_pago, p_monto, 'pagado', CURRENT_TIMESTAMP);
END; $$;

CREATE OR REPLACE PROCEDURE turismo.sp_cancelar_reservacion(p_id_reservacion integer, p_motivo text)
LANGUAGE plpgsql AS $$
DECLARE v_estado varchar(15);
BEGIN
    SELECT estado INTO v_estado FROM turismo.reservacion WHERE id_reservacion = p_id_reservacion;
    IF v_estado IS NULL THEN RAISE EXCEPTION 'La reservación % no existe', p_id_reservacion; END IF;
    IF v_estado = 'cancelada' THEN RAISE EXCEPTION 'La reservación % ya está cancelada', p_id_reservacion; END IF;
    UPDATE turismo.reservacion SET estado = 'cancelada', notas = COALESCE(notas, '') || ' Cancelada: ' || p_motivo WHERE id_reservacion = p_id_reservacion;
EXCEPTION WHEN others THEN RAISE EXCEPTION 'Error al cancelar: %', SQLERRM;
END; $$;

CREATE OR REPLACE PROCEDURE turismo.sp_registrar_reservacion(p_id_cliente integer, p_id_salida integer, p_num_personas integer)
LANGUAGE plpgsql AS $$
DECLARE v_permitido boolean; v_motivo text; v_precio numeric;
BEGIN
    SELECT permitido, motivo INTO v_permitido, v_motivo FROM turismo.fn_puede_reservar(p_id_cliente, p_id_salida, p_num_personas);
    IF NOT v_permitido THEN RAISE EXCEPTION 'No se puede reservar: %', v_motivo; END IF;
    SELECT r.precio_por_persona INTO v_precio FROM turismo.salida s JOIN turismo.ruta r ON r.id_ruta = s.id_ruta WHERE s.id_salida = p_id_salida;
    INSERT INTO turismo.reservacion (id_cliente, id_salida, num_personas, precio_unitario) VALUES (p_id_cliente, p_id_salida, p_num_personas, v_precio);
END; $$;

CREATE OR REPLACE PROCEDURE turismo.sp_crear_usuario_cliente(p_nombre varchar, p_apellido_pat varchar, p_correo varchar, p_nombre_usuario varchar, p_contrasena_hash varchar, p_fecha_nacimiento date)
LANGUAGE plpgsql AS $$
DECLARE v_id_persona integer; v_id_rol_cliente integer;
BEGIN
    INSERT INTO turismo.persona (nombre, apellido_pat, correo, nombre_usuario, contrasena_hash) VALUES (p_nombre, p_apellido_pat, p_correo, p_nombre_usuario, p_contrasena_hash) RETURNING id_persona INTO v_id_persona;
    INSERT INTO turismo.cliente (id_cliente, fecha_nacimiento) VALUES (v_id_persona, p_fecha_nacimiento);
    SELECT id_rol INTO v_id_rol_cliente FROM turismo.rol WHERE nombre = 'Cliente';
    INSERT INTO turismo.persona_rol (id_persona, id_rol) VALUES (v_id_persona, v_id_rol_cliente);
EXCEPTION 
    WHEN unique_violation THEN RAISE EXCEPTION 'El correo o nombre de usuario ya están registrados.';
    WHEN others THEN RAISE EXCEPTION 'Error inesperado: %', SQLERRM;
END; $$;

-- PROCEDIMIENTO EXTRA QUE TE FALTABA DE TU ARCHIVO UNION
CREATE OR REPLACE PROCEDURE turismo.sp_cancelar_salida_y_reservas(p_id_salida INTEGER)
LANGUAGE plpgsql AS $$
BEGIN
    UPDATE turismo.salida SET estado = 'cancelada' WHERE id_salida = p_id_salida;
    UPDATE turismo.reservacion SET estado = 'cancelada' WHERE id_salida = p_id_salida AND estado <> 'cancelada';
    RAISE NOTICE 'Salida % y sus reservaciones canceladas', p_id_salida;
END; $$;

-- =====================================================================
-- 6. CATÁLOGOS Y DATOS MAESTROS (Tus inserciones originales)
-- =====================================================================
INSERT INTO turismo.actividad (nombre, descripcion) VALUES
    ('Ciclismo', 'Descubre la emoción del ciclismo con nuestra empresa de turismo.'),
    ('Senderismo', 'Conecta con la naturaleza a través de nuestras rutas de senderismo.'),
    ('Tour Guiado', 'Vive experiencias únicas con nuestros tours guiados.');

INSERT INTO turismo.metodo_pago (nombre) VALUES ('Transferencia'), ('Efectivo'), ('Tarjeta');
INSERT INTO turismo.condicion_medica (nombre) VALUES ('Diabetes'), ('Presión alta'), ('Alergia'), ('Otra');
INSERT INTO turismo.rol (nombre, descripcion) VALUES 
    ('Administrador', 'Acceso total al sistema.'), ('Cliente', 'Usuario final.'), 
    ('Guía', 'Dirige salidas.'), ('Desarrollador', 'Mantenimiento.');

-- TUS 137 PERSONAS
INSERT INTO turismo.persona (nombre, apellido_pat, apellido_mat, correo, telefono, nombre_usuario, contrasena_hash) VALUES
('Alberto Abisai', 'Lopez', 'Ramirez', 'alberto.lopez@turismo.com', '9516406444', 'alberto', 'admin1234'),
('Luis Alejandro', 'Rios', 'Robles', 'luis.rios@turismo.com', '9518801207', 'luis', 'admin1234'),
('Manuel', 'Hernandez', 'Dominguez', 'manuel.hernandez36@email.com', '9518411939', 'manuel', 'desa1234'),
('Andres', 'Ruiz', 'Gutierrez', 'andres.ruiz95@email.com', '9518418210', 'andres', 'desa1234'),
('Rafael', 'Beltran', 'Dominguez', 'rafael.beltran70@email.com', '9514585314', 'rafael', 'desa1234'),
('Hector', 'Zamora', 'Aguirre', 'hector.zamora5@email.com', '9519576076', 'hector', 'desa1234'),
('Laura', 'Rivera', 'Mendoza', 'laura.rivera30@email.com', '9518938746', 'laura', 'desa1234'),
('Pedro', 'Avila', 'Romero', 'pedro.avila92@email.com', '9513846949', 'pedro', 'guia1234'),
('Renata', 'Ruiz', 'Luna', 'renata.ruiz76@email.com', '9512422633', 'renata', 'guia1234'),
('Lorena', 'Garcia', 'Quintero', 'lorena.garcia21@email.com', '9515761145', 'lorena', 'guia1234'),
('Santiago', 'Contreras', 'Silva', 'santiago.contreras20@email.com', '9519647849', 'santiago', 'guia1234'),
('Valeria', 'Quintero', 'Contreras', 'valeria.quintero14@email.com', '9516623525', 'valeria', 'guia1234'),
('Diana', 'Vazquez', 'Gomez', 'diana.vazquez46@email.com', '9512566777', 'diana', 'guia1234'),
('Cristian', 'Cuevas', 'Fernandez', 'cristian.cuevas6@email.com', '9514940441', 'cristian', 'guia1234'),
('Alan', 'Figueroa', 'Morales', 'alan.figueroa49@email.com', '9516207974', 'alan', 'guia1234'),
('Alejandro', 'Juarez', 'Guerrero', 'alejandro.juarez81@email.com', '9514768844', 'alejandro', 'guia1234'),
('Ernesto', 'Montes', 'Moreno', 'ernesto.montes91@email.com', '9514340845', 'ernesto', 'guia1234'),
('Monica', 'Gonzalez', 'Galindo', 'monica.gonzalez30@email.com', '9513472189', 'monica', 'guia1234'),
('Alvaro', 'Flores', 'Herrera', 'alvaro.flores13@email.com', '9511409790', 'alvaro', 'guia1234'),
('Leticia', 'Silva', 'Valdez', 'leticia.silva82@email.com', '9511775337', 'leticia', 'guia1234'),
('Rocio', 'Ramos', 'Salazar', 'rocio.ramos46@email.com', '9515107776', 'rocio', 'guia1234'),
('Fernanda', 'Tapia', 'Rojas', 'fernanda.tapia90@email.com', '9518971465', 'fernanda', 'guia1234'),
('Roberto', 'Cuevas', 'Villanueva', 'roberto.cuevas22@email.com', '9512221854', 'roberto', 'guia1234'),
('Andres', 'Ramos', 'Estrada', 'andres1.ramos49@email.com', '9518640615', 'andres1', 'guia1234'),
('Carla', 'Villanueva', 'Maldonado', 'carla.villanueva72@email.com', '9517953166', 'carla', 'guia1234'),
('Cesar', 'Lara', 'Vega', 'cesar.lara99@email.com', '9514262081', 'cesar', 'guia1234'),
('Ricardo', 'Herrera', 'Lopez', 'ricardo.herrera41@email.com', '9517442089', 'ricardo', 'guia1234'),
('Sebastian', 'Rojas', 'Ramirez', 'sebastian.rojas28@email.com', '9519294272', 'sebastian', 'guia1234'),
('Ramon', 'Mendoza', 'Franco', 'ramon.mendoza64@email.com', '9517705062', 'ramon', 'guia1234'),
('Regina', 'Cabrera', 'Valdez', 'regina.cabrera19@email.com', '9515093379', 'regina', 'guia1234'),
('Brenda', 'Gutierrez', 'Aguilar', 'brenda.gutierrez96@email.com', '9513475836', 'brenda', 'guia1234'),
('Brenda', 'Guillen', 'Ochoa', 'brenda1.guillen55@email.com', '9511093026', 'brenda1', 'guia1234'),
('Sebastian', 'Pena', 'Ruiz', 'sebastian1.pena18@email.com', '9512788238', 'sebastian1', 'guia1234'),
('Xochitl', 'Rivera', 'Padilla', 'xochitl.rivera7@email.com', '9518132769', 'xochitl', 'guia1234'),
('Manuel', 'Chavez', 'Arellano', 'manuel1.chavez21@email.com', '9514671545', 'manuel1', 'guia1234'),
('Santiago', 'Bernal', 'Ramirez', 'santiago1.bernal50@email.com', '9513950888', 'santiago1', 'guia1234'),
('Leticia', 'Bernal', 'Estrada', 'leticia1.bernal68@email.com', '9519689889', 'leticia1', 'guia1234'),
('Gustavo', 'Juarez', 'Rodriguez', 'gustavo.juarez88@email.com', '9518793853', 'gustavo', 'cliente1234'),
('Rosa', 'Lara', 'Figueroa', 'rosa.lara97@email.com', '9511842524', 'rosa', 'cliente1234'),
('Emilio', 'Serrano', 'Cabrera', 'emilio.serrano44@email.com', '9515180853', 'emilio', 'cliente1234'),
('Manuel', 'Guerrero', 'Ibarra', 'manuel2.guerrero21@email.com', '9513036059', 'manuel2', 'cliente1234'),
('Kevin', 'Garcia', 'Trujillo', 'kevin.garcia93@email.com', '9518658158', 'kevin', 'cliente1234'),
('Brenda', 'Cordova', 'Quintero', 'brenda2.cordova23@email.com', '9513237058', 'brenda2', 'cliente1234'),
('Lucia', 'Arellano', 'Rios', 'lucia.arellano82@email.com', '9518795419', 'lucia', 'cliente1234'),
('Felipe', 'Chavez', 'Salazar', 'felipe.chavez98@email.com', '9519910914', 'felipe', 'cliente1234'),
('Martha', 'Gallegos', 'Tovar', 'martha.gallegos68@email.com', '9516323376', 'martha', 'cliente1234'),
('Juan', 'Bernal', 'Vega', 'juan.bernal63@email.com', '9518425149', 'juan', 'cliente1234'),
('Luis', 'Cruz', 'Pena', 'luis1.cruz40@email.com', '9519468772', 'luis1', 'cliente1234'),
('Natalia', 'Sanchez', 'Medina', 'natalia.sanchez73@email.com', '9518159521', 'natalia', 'cliente1234'),
('Alejandro', 'Flores', 'Zuniga', 'alejandro1.flores63@email.com', '9518481188', 'alejandro1', 'cliente1234'),
('Monica', 'Quintero', 'Figueroa', 'monica1.quintero99@email.com', '9513670226', 'monica1', 'cliente1234'),
('Antonio', 'Reyes', 'Galindo', 'antonio.reyes61@email.com', '9518963715', 'antonio', 'cliente1234'),
('Arturo', 'Fernandez', 'Rosales', 'arturo.fernandez78@email.com', '9518550917', 'arturo', 'cliente1234'),
('Santiago', 'Mendoza', 'Gallegos', 'santiago2.mendoza97@email.com', '9515348512', 'santiago2', 'cliente1234'),
('Alejandra', 'Rangel', 'Molina', 'alejandra.rangel52@email.com', '9515147994', 'alejandra', 'cliente1234'),
('Elsa', 'Cervantes', 'Carrillo', 'elsa.cervantes58@email.com', '9515652512', 'elsa', 'cliente1234'),
('Francisco', 'Aguilar', 'Ruiz', 'francisco.aguilar9@email.com', '9519745959', 'francisco', 'cliente1234'),
('Benjamin', 'Martinez', 'Zamora', 'benjamin.martinez71@email.com', '9519130188', 'benjamin', 'cliente1234'),
('Rodrigo', 'Zamora', 'Ruiz', 'rodrigo.zamora1@email.com', '9515013879', 'rodrigo', 'cliente1234'),
('Roberto', 'Pineda', 'Arellano', 'roberto1.pineda8@email.com', '9515606980', 'roberto1', 'cliente1234'),
('Rodrigo', 'Ramirez', 'Lopez', 'rodrigo1.ramirez43@email.com', '9518379837', 'rodrigo1', 'cliente1234'),
('Roberto', 'Bautista', 'Medina', 'roberto2.bautista36@email.com', '9512299954', 'roberto2', 'cliente1234'),
('Miranda', 'Mendoza', 'Gallegos', 'miranda.mendoza17@email.com', '9515793722', 'miranda', 'cliente1234'),
('Cristina', 'Aguilar', 'Pacheco', 'cristina.aguilar53@email.com', '9514934149', 'cristina', 'cliente1234'),
('Emiliano', 'Miranda', 'Aguirre', 'emiliano.miranda53@email.com', '9515558623', 'emiliano', 'cliente1234'),
('Brayan', 'Zuniga', 'Perez', 'brayan.zuniga87@email.com', '9516634586', 'brayan', 'cliente1234'),
('Veronica', 'Sanchez', 'Cortes', 'veronica.sanchez94@email.com', '9516363836', 'veronica', 'cliente1234'),
('Benjamin', 'Diaz', 'Aguilar', 'benjamin1.diaz25@email.com', '9512351868', 'benjamin1', 'cliente1234'),
('Enrique', 'Figueroa', 'Luna', 'enrique.figueroa18@email.com', '9513321531', 'enrique', 'cliente1234'),
('Santiago', 'Jimenez', 'Silva', 'santiago3.jimenez60@email.com', '9513530518', 'santiago3', 'cliente1234'),
('Jessica', 'Torres', 'Cervantes', 'jessica.torres71@email.com', '9514879923', 'jessica', 'cliente1234'),
('Veronica', 'Perez', 'Franco', 'veronica1.perez70@email.com', '9517426265', 'veronica1', 'cliente1234'),
('Ana', 'Rivera', 'Padilla', 'ana.rivera31@email.com', '9513563646', 'ana', 'cliente1234'),
('Arturo', 'Nunez', 'Acosta', 'arturo1.nunez62@email.com', '9514589533', 'arturo1', 'cliente1234'),
('Ignacio', 'Cortes', 'Sanchez', 'ignacio.cortes22@email.com', '9512077581', 'ignacio', 'cliente1234'),
('Leticia', 'Garcia', 'Espinoza', 'leticia2.garcia34@email.com', '9517960328', 'leticia2', 'cliente1234'),
('Kevin', 'Navarro', 'Aguirre', 'kevin1.navarro90@email.com', '9517838382', 'kevin1', 'cliente1234'),
('Miranda', 'Chavez', 'Moreno', 'miranda1.chavez38@email.com', '9516551268', 'miranda1', 'cliente1234'),
('Valeria', 'Sanchez', 'Ochoa', 'valeria1.sanchez95@email.com', '9518816912', 'valeria1', 'cliente1234'),
('Gabriela', 'Guillen', 'Delgado', 'gabriela.guillen8@email.com', '9517975534', 'gabriela', 'cliente1234'),
('Jorge', 'Ochoa', 'Mejia', 'jorge.ochoa65@email.com', '9512044645', 'jorge', 'cliente1234'),
('Raul', 'Sanchez', 'Bautista', 'raul.sanchez11@email.com', '9514470105', 'raul', 'cliente1234'),
('Paola', 'Ramirez', 'Bernal', 'paola.ramirez9@email.com', '9518048838', 'paola', 'cliente1234'),
('Pablo', 'Cortes', 'Morales', 'pablo.cortes73@email.com', '9517534336', 'pablo', 'cliente1234'),
('Jessica', 'Ochoa', 'Bernal', 'jessica1.ochoa6@email.com', '9511327691', 'jessica1', 'cliente1234'),
('Alejandro', 'Mendez', 'Galindo', 'alejandro2.mendez75@email.com', '9517381734', 'alejandro2', 'cliente1234'),
('Ramon', 'Fernandez', 'Alvarez', 'ramon1.fernandez86@email.com', '9519002392', 'ramon1', 'cliente1234'),
('Ramon', 'Medina', 'Fernandez', 'ramon2.medina51@email.com', '9511098919', 'ramon2', 'cliente1234'),
('Teresa', 'Tapia', 'Cabrera', 'teresa.tapia39@email.com', '9516901533', 'teresa', 'cliente1234'),
('Alan', 'Delgado', 'Padilla', 'alan1.delgado10@email.com', '9516009888', 'alan1', 'cliente1234'),
('Carlos', 'Valdez', 'Quiroz', 'carlos.valdez73@email.com', '9517542890', 'carlos', 'cliente1234'),
('Veronica', 'Torres', 'Figueroa', 'veronica2.torres28@email.com', '9518030010', 'veronica2', 'cliente1234'),
('Brenda', 'Reyes', 'Soto', 'brenda3.reyes9@email.com', '9514700025', 'brenda3', 'cliente1234'),
('Andres', 'Salazar', 'Navarro', 'andres2.salazar21@email.com', '9519191131', 'andres2', 'cliente1234'),
('Thiago', 'Gallegos', 'Pineda', 'thiago.gallegos39@email.com', '9514681284', 'thiago', 'cliente1234'),
('Carlos', 'Tapia', 'Juarez', 'carlos1.tapia39@email.com', '9515579094', 'carlos1', 'cliente1234'),
('Rafael', 'Gutierrez', 'Fernandez', 'rafael1.gutierrez15@email.com', '9518312114', 'rafael1', 'cliente1234'),
('Lucia', 'Guillen', 'Juarez', 'lucia1.guillen20@email.com', '9519147720', 'lucia1', 'cliente1234'),
('Carla', 'Navarro', 'Cuevas', 'carla1.navarro27@email.com', '9511486955', 'carla1', 'cliente1234'),
('Norma', 'Alvarez', 'Lara', 'norma.alvarez82@email.com', '9517523941', 'norma', 'cliente1234'),
('Brenda', 'Cordova', 'Acosta', 'brenda4.cordova33@email.com', '9516639317', 'brenda4', 'cliente1234'),
('Patricia', 'Rivera', 'Villanueva', 'patricia.rivera55@email.com', '9517783308', 'patricia', 'cliente1234'),
('Salvador', 'Gonzalez', 'Garcia', 'salvador.gonzalez43@email.com', '9513768991', 'salvador', 'cliente1234'),
('Teresa', 'Villanueva', 'Fernandez', 'teresa1.villanueva21@email.com', '9518841505', 'teresa1', 'cliente1234'),
('Dario', 'Juarez', 'Pineda', 'dario.juarez55@email.com', '9513141239', 'dario', 'cliente1234'),
('Carlos', 'Cruz', 'Torres', 'carlos2.cruz89@email.com', '9519961107', 'carlos2', 'cliente1234'),
('Alberto', 'Gallegos', 'Lopez', 'alberto1.gallegos48@email.com', '9511452421', 'alberto1', 'cliente1234'),
('Beatriz', 'Ibarra', 'Reyes', 'beatriz.ibarra6@email.com', '9517610562', 'beatriz', 'cliente1234'),
('Octavio', 'Pena', 'Gonzalez', 'octavio.pena46@email.com', '9511454696', 'octavio', 'cliente1234'),
('Fernanda', 'Lara', 'Aguilar', 'fernanda1.lara86@email.com', '9512408404', 'fernanda1', 'cliente1234'),
('Rafael', 'Miranda', 'Tovar', 'rafael2.miranda72@email.com', '9518190929', 'rafael2', 'cliente1234'),
('Leonardo', 'Quiroz', 'Guillen', 'leonardo.quiroz20@email.com', '9513276659', 'leonardo', 'cliente1234'),
('Pablo', 'Ramos', 'Castillo', 'pablo1.ramos53@email.com', '9518746014', 'pablo1', 'cliente1234'),
('Pedro', 'Castillo', 'Dominguez', 'pedro1.castillo43@email.com', '9514048907', 'pedro1', 'cliente1234'),
('Jimena', 'Tapia', 'Dominguez', 'jimena.tapia32@email.com', '9511843636', 'jimena', 'cliente1234'),
('Emilio', 'Ramos', 'Osorio', 'emilio1.ramos14@email.com', '9515364698', 'emilio1', 'cliente1234'),
('Leticia', 'Lopez', 'Pacheco', 'leticia3.lopez29@email.com', '9517360307', 'leticia3', 'cliente1234'),
('Alejandra', 'Valdez', 'Soto', 'alejandra1.valdez40@email.com', '9516492066', 'alejandra1', 'cliente1234'),
('Rodrigo', 'Ruiz', 'Hernandez', 'rodrigo2.ruiz85@email.com', '9514551070', 'rodrigo2', 'cliente1234'),
('Daniela', 'Cortes', 'Campos', 'daniela.cortes36@email.com', '9518628588', 'daniela', 'cliente1234'),
('Monica', 'Serrano', 'Silva', 'monica2.serrano45@email.com', '9516483562', 'monica2', 'cliente1234'),
('Sebastian', 'Beltran', 'Figueroa', 'sebastian2.beltran43@email.com', '9516662319', 'sebastian2', 'cliente1234'),
('Laura', 'Cruz', 'Fernandez', 'laura1.cruz23@email.com', '9517360682', 'laura1', 'cliente1234'),
('Brenda', 'Lopez', 'Diaz', 'brenda5.lopez77@email.com', '9515668371', 'brenda5', 'cliente1234'),
('Bruno', 'Soto', 'Zuniga', 'bruno.soto41@email.com', '9518072684', 'bruno', 'cliente1234'),
('Bruno', 'Cuevas', 'Bautista', 'bruno1.cuevas15@email.com', '9515232413', 'bruno1', 'cliente1234'),
('Marcos', 'Montes', 'Moreno', 'marcos.montes33@email.com', '9512374158', 'marcos', 'cliente1234'),
('Carmen', 'Pineda', 'Ibarra', 'carmen.pineda1@email.com', '9518890439', 'carmen', 'cliente1234'),
('Felipe', 'Pena', 'Ibarra', 'felipe1.pena9@email.com', '9511325197', 'felipe1', 'cliente1234'),
('Lorenzo', 'Quiroz', 'Delgado', 'lorenzo.quiroz85@email.com', '9511873851', 'lorenzo', 'cliente1234'),
('Isabel', 'Trujillo', 'Rios', 'isabel.trujillo65@email.com', '9516871360', 'isabel', 'cliente1234'),
('Esther', 'Tapia', 'Nunez', 'esther.tapia42@email.com', '9514761823', 'esther', 'cliente1234'),
('Paulina', 'Osorio', 'Guerrero', 'paulina.osorio71@email.com', '9512151225', 'paulina', 'cliente1234'),
('Antonio', 'Moreno', 'Mendez', 'antonio1.moreno86@email.com', '9511675419', 'antonio1', 'cliente1234'),
('Leticia', 'Beltran', 'Guillen', 'leticia4.beltran23@email.com', '9511520596', 'leticia4', 'cliente1234'),
('Alicia', 'Cortes', 'Juarez', 'alicia.cortes1@email.com', '9515148725', 'alicia', 'cliente1234'),
('Alicia', 'Navarro', 'Alvarez', 'alicia1.navarro56@email.com', '9514344717', 'alicia1', 'cliente1234');

-- ASIGNACIÓN DE ROLES
INSERT INTO turismo.persona_rol (id_persona, id_rol)
SELECT gs, 1 FROM generate_series(1, 2) AS gs
UNION ALL SELECT gs, 4 FROM generate_series(3, 7) AS gs
UNION ALL SELECT gs, 3 FROM generate_series(8, 37) AS gs
UNION ALL SELECT gs, 2 FROM generate_series(38, 137) AS gs;

-- GUÍAS Y ACTIVIDADES
INSERT INTO turismo.guia (id_guia, descripcion, activo)
SELECT id_p, CASE
        WHEN id_p BETWEEN 8 AND 17 THEN 'Guía especializado en ciclismo de montaña.'
        WHEN id_p BETWEEN 18 AND 27 THEN 'Guía cultural e histórico con amplia experiencia.'
        ELSE 'Guía certificado en senderismo de alta y media montaña.'
    END, true
FROM generate_series(8, 37) AS id_p;

INSERT INTO turismo.guia_actividad (id_guia, id_actividad)
SELECT id_p, 1 FROM generate_series(8, 17) AS id_p
UNION ALL SELECT id_p, 3 FROM generate_series(18, 27) AS id_p
UNION ALL SELECT id_p, 2 FROM generate_series(28, 37) AS id_p;

-- CLIENTES Y CONDICIONES
INSERT INTO turismo.cliente (id_cliente, fecha_nacimiento, peso_kg, altura_m, contacto_emergencia_nombre, contacto_emergencia_telefono)
SELECT id_p, (DATE '1970-01-01' + ((id_p * 137) % 13000) * INTERVAL '1 day')::date,
    ROUND((52.0 + ((id_p * 17) % 480) / 10.0)::numeric, 2), ROUND((1.52 + ((id_p * 7) % 40) / 100.0)::numeric, 2),
    'Contacto Emergencia ' || id_p, '951' || LPAD((1000000 + ((id_p * 7919) % 8999999))::text, 7, '0')
FROM generate_series(38, 137) AS id_p;

INSERT INTO turismo.cliente_condicion_medica (id_cliente, id_condicion_medica, descripcion)
SELECT id_p, ((id_p - 38) % 4) + 1 AS id_condicion_medica,
    CASE ((id_p - 38) % 4) + 1
        WHEN 1 THEN 'Diabetes controlada con dieta y medicación; portar snack de emergencia.'
        WHEN 2 THEN 'Presión arterial alta controlada; evitar esfuerzos extremos sin pausas.'
        WHEN 3 THEN 'Alergia leve a picaduras de insectos o polvo; lleva antihistamínico.'
        ELSE 'Condición médica registrada para seguimiento preventivo durante el recorrido.'
    END
FROM generate_series(38, 67) AS id_p;

-- RUTAS (Las 18)
INSERT INTO turismo.ruta (id_actividad, nombre, descripcion, dificultad, distancia_km, duracion_horas, punto_encuentro, precio_por_persona, cupo_maximo, activa) VALUES
(1, 'Ruta de Monte Alban', 'Recorrido ciclista solo de ida sin pausas prolongadas.', 'Intermedia', 18.50, 2.5, 'Zócalo de Oaxaca de Juárez', 350.00, 15, true),
(1, 'Ruta del Centro Historico', 'Recorrido urbano en bicicleta por las calles.', 'Fácil', 11.00, 2.0, 'Andador Turístico Macedonio Alcalá', 250.00, 20, true),
(1, 'Ruta de Tlacolula', 'Travesía ciclista de larga distancia de 66 km.', 'Difícil', 66.00, 5.0, 'Parque El Llano, Oaxaca', 550.00, 12, true),
(1, 'Ruta de Nacho Libre', 'Ruta ciclista de dificultad baja hacia San Lorenzo.', 'Fácil', 16.00, 2.5, 'Fuente de las 8 Regiones, Oaxaca', 280.00, 18, true),
(1, 'Ruta de la Montaña Sagrada del Agua', 'Ascenso y travesía ciclista de nivel intermedio.', 'Intermedia', 24.00, 3.5, 'Mirador de San Felipe del Agua', 420.00, 14, true),
(3, 'Ruta 1 - Mitla', 'Recorrido guiado cultural y natural por Hierve el Agua.', 'Fácil', 48.00, 8.0, 'Macroplaza / Centro Histórico', 680.00, 20, true),
(3, 'Ruta 2 - Mitla', 'Tour guiado por el circuito de Tlacochahuaya.', 'Fácil', 42.00, 7.0, 'Centro Histórico de Oaxaca', 580.00, 20, true),
(3, 'Ruta 3 - Mitla', 'Experiencia guiada enfocada en las Cuevas de Mitla.', 'Fácil', 38.00, 6.5, 'Centro Histórico de Oaxaca', 540.00, 20, true),
(3, 'Ruta 1 - Monte Alban', 'Tour guiado clásico por Monte Albán.', 'Fácil', 35.00, 7.0, 'Centro Histórico de Oaxaca', 560.00, 20, true),
(3, 'Ruta 2 - Monte Alban', 'Recorrido guiado por Santa María Atzompa.', 'Fácil', 28.00, 6.0, 'Centro Histórico de Oaxaca', 500.00, 20, true),
(3, 'Ruta Dominica', 'Tour guiado de largo aliento por la Ruta Mixteca.', 'Intermedia', 95.00, 9.0, 'Terminal / Centro Histórico', 850.00, 16, true),
(3, 'Ruta de las Artesanías', 'Recorrido guiado por talleres y mercados.', 'Fácil', 45.00, 7.5, 'Centro Histórico de Oaxaca', 590.00, 20, true),
(3, 'Ruta del Mezcal', 'Tour guiado especializado en la cultura mezcalera.', 'Fácil', 52.00, 8.0, 'Centro Histórico de Oaxaca', 720.00, 18, true),
(2, 'San Jose del Pacifico-San Mateo del Rio', 'Caminata de senderismo por bosque nublado.', 'Intermedia', 12.50, 4.5, 'San José del Pacífico, Oaxaca', 460.00, 15, true),
(2, 'San Antonio de la CAL-Rojas de Cuhutemo', 'Sendero de montaña que enlaza el cerro.', 'Intermedia', 14.00, 4.0, 'San Antonio de la Cal, Oaxaca', 380.00, 15, true),
(2, 'Cuajimoloyas-Latuvis', 'Ruta de senderismo de alta montaña a más de 3,000 msnm.', 'Difícil', 15.50, 5.5, 'Pueblos Mancomunados', 520.00, 12, true),
(2, 'Sierra Norte: LLano Grande-Lachatao', 'Caminata en la Sierra Norte con miradores naturales.', 'Intermedia', 13.00, 5.0, 'Llano Grande, Sierra Norte', 480.00, 14, true),
(2, 'Jardin Botanico (Parque Helia Bravo)', 'Recorrido guiado a pie por el Jardín Botánico.', 'Fácil', 4.50, 2.0, 'Acceso Jardín Botánico', 220.00, 20, true);

-- =====================================================================
-- 7. DATOS DE PRUEBA (Salidas, Reservaciones, Pagos y Comentarios)
-- =====================================================================
-- Desactivamos temporalmente los triggers para poder insertar datos históricos de prueba
SET session_replication_role = 'replica';

-- Salidas
INSERT INTO turismo.salida (id_ruta, id_guia, fecha_salida, hora_salida, estado) VALUES
(1, 8, CURRENT_DATE - 5, '08:00', 'realizada'),
(6, 18, CURRENT_DATE - 2, '07:00', 'realizada'),
(2, 9, CURRENT_DATE + 2, '09:00', 'programada'),
(3, 10, CURRENT_DATE + 5, '08:00', 'programada');

-- Reservaciones
INSERT INTO turismo.reservacion (id_cliente, id_salida, num_personas, precio_unitario, estado) VALUES
(38, 1, 2, 350.00, 'confirmada'),
(39, 1, 1, 350.00, 'cancelada'),
(40, 2, 2, 680.00, 'confirmada'),
(41, 3, 4, 250.00, 'pendiente'),
(42, 4, 1, 550.00, 'confirmada');

-- Pagos
INSERT INTO turismo.pago (id_reservacion, id_metodo_pago, monto, estado, fecha_pago) VALUES
(1, 1, 700.00, 'pagado', CURRENT_TIMESTAMP),
(3, 2, 680.00, 'pagado', CURRENT_TIMESTAMP),
(4, 1, 500.00, 'pagado', CURRENT_TIMESTAMP),
(5, 3, 275.00, 'pagado', CURRENT_TIMESTAMP);

-- Comentarios
INSERT INTO turismo.comentario (id_cliente, id_ruta, contenido, calificacion) VALUES
(38, 1, 'Excelente ruta, muy recomendada.', 5),
(40, 6, 'Los guías son muy amables.', 4);

-- Reactivamos los triggers
SET session_replication_role = 'origin';

COMMIT;

-- =====================================================================
-- 8. ROLES Y SEGURIDAD
-- =====================================================================
CREATE ROLE turismo_owner NOLOGIN;
CREATE ROLE turismo_dev LOGIN PASSWORD 'turismoGuiasdev' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE ROLE turismo_app LOGIN PASSWORD 'turismoGuiasapp' NOSUPERUSER NOCREATEDB NOCREATEROLE;

DO $$
DECLARE r record;
BEGIN
    FOR r IN SELECT tablename FROM pg_tables WHERE schemaname='turismo' LOOP
        EXECUTE format('ALTER TABLE turismo.%I OWNER TO turismo_owner', r.tablename);
    END LOOP;
    FOR r IN SELECT viewname FROM pg_views WHERE schemaname='turismo' LOOP
        EXECUTE format('ALTER VIEW turismo.%I OWNER TO turismo_owner', r.viewname);
    END LOOP;
    FOR r IN SELECT p.oid::regprocedure AS fname FROM pg_proc p WHERE p.pronamespace = 'turismo'::regnamespace LOOP
        EXECUTE format('ALTER FUNCTION %s OWNER TO turismo_owner', r.fname);
    END LOOP;
END $$;

GRANT CONNECT ON DATABASE turismo_recorridos TO turismo_dev, turismo_app;
GRANT USAGE ON SCHEMA turismo TO turismo_dev, turismo_app;

REVOKE ALL ON DATABASE turismo_recorridos FROM PUBLIC;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
REVOKE ALL ON SCHEMA turismo FROM PUBLIC;

GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA turismo TO turismo_dev;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA turismo TO turismo_dev;
GRANT ALL PRIVILEGES ON ALL FUNCTIONS IN SCHEMA turismo TO turismo_dev;
GRANT CREATE ON SCHEMA turismo TO turismo_dev;
GRANT turismo_owner TO turismo_dev;

GRANT SELECT ON ALL TABLES IN SCHEMA turismo TO turismo_app;
GRANT INSERT, UPDATE, DELETE ON
    turismo.persona, turismo.cliente, turismo.guia, turismo.guia_actividad, 
    turismo.cliente_condicion_medica, turismo.persona_rol, turismo.lugar, 
    turismo.ruta, turismo.ruta_lugar, turismo.salida, turismo.reservacion, 
    turismo.pago, turismo.comentario
TO turismo_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA turismo TO turismo_app;

ALTER DATABASE turismo_recorridos SET search_path = turismo, public;
ALTER ROLE turismo_owner SET search_path = turismo, public;
ALTER ROLE turismo_dev SET search_path = turismo, public;
ALTER ROLE turismo_app SET search_path = turismo, public;