SET client_encoding TO 'UTF8';
DROP SCHEMA IF EXISTS chibchaweb CASCADE;
CREATE SCHEMA chibchaweb;
SET search_path TO chibchaweb;

CREATE TABLE contratante (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    tipo_documento VARCHAR(9) NOT NULL,
    numero_documento VARCHAR(20) NOT NULL,
    correo VARCHAR(254) NOT NULL,
    telefono VARCHAR(16) NOT NULL,
    direccion_linea VARCHAR(150) NOT NULL,
    direccion_ciudad VARCHAR(80) NOT NULL,
    direccion_region VARCHAR(80) NOT NULL,
    direccion_codigo_postal VARCHAR(10),
    direccion_codigo_pais CHAR(2) NOT NULL,
    estado VARCHAR(8) NOT NULL,
    fecha_registro DATE NOT NULL,
    CONSTRAINT pk_contratante PRIMARY KEY (id),
    CONSTRAINT uq_contratante_tipo_documento_numero_documento UNIQUE (tipo_documento, numero_documento),
    CONSTRAINT ck_contratante_tipo_documento CHECK (tipo_documento IN ('CC', 'CE', 'NIT', 'PASAPORTE')),
    CONSTRAINT ck_contratante_numero_documento CHECK (numero_documento ~ '^[A-Za-z0-9-]{5,20}$'),
    CONSTRAINT ck_contratante_correo CHECK (correo ~ '^[^@[:space:]]+@[^@[:space:]]+[.][^@[:space:]]+$'),
    CONSTRAINT ck_contratante_telefono CHECK (telefono ~ '^[+][1-9][0-9]{6,14}$'),
    CONSTRAINT ck_contratante_direccion_linea CHECK (char_length(direccion_linea) >= 5),
    CONSTRAINT ck_contratante_direccion_ciudad CHECK (char_length(direccion_ciudad) >= 2),
    CONSTRAINT ck_contratante_direccion_region CHECK (char_length(direccion_region) >= 2),
    CONSTRAINT ck_contratante_direccion_codigo_pais CHECK (direccion_codigo_pais ~ '^[A-Z]{2}$'),
    CONSTRAINT ck_contratante_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
);

CREATE TABLE distribuidor (
    id INTEGER NOT NULL,
    razon_social VARCHAR(120) NOT NULL,
    nombre_contacto VARCHAR(80) NOT NULL,
    beneficiario_cheque VARCHAR(120) NOT NULL,
    categoria VARCHAR(7) NOT NULL,
    fecha_vigencia_categoria DATE NOT NULL,
    CONSTRAINT pk_distribuidor PRIMARY KEY (id),
    CONSTRAINT fk_distribuidor_contratante FOREIGN KEY (id) REFERENCES contratante (id) ON DELETE CASCADE,
    CONSTRAINT ck_distribuidor_razon_social CHECK (char_length(razon_social) >= 1),
    CONSTRAINT ck_distribuidor_nombre_contacto CHECK (char_length(nombre_contacto) >= 1),
    CONSTRAINT ck_distribuidor_beneficiario_cheque CHECK (char_length(beneficiario_cheque) >= 1),
    CONSTRAINT ck_distribuidor_categoria CHECK (categoria IN ('BASICO', 'PREMIUM'))
);

CREATE TABLE cliente (
    id INTEGER NOT NULL,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL DEFAULT '',
    id_distribuidor INTEGER,
    CONSTRAINT pk_cliente PRIMARY KEY (id),
    CONSTRAINT fk_cliente_contratante FOREIGN KEY (id) REFERENCES contratante (id) ON DELETE CASCADE,
    CONSTRAINT fk_cliente_distribuidor FOREIGN KEY (id_distribuidor) REFERENCES distribuidor (id),
    CONSTRAINT ck_cliente_nombres CHECK (char_length(nombres) >= 1)
);
CREATE INDEX ix_cliente_distribuidor ON cliente (id_distribuidor);

CREATE TABLE autorizacion_tratamiento_datos (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_titular INTEGER NOT NULL,
    version_politica VARCHAR(20) NOT NULL,
    fecha_aceptacion TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_autorizacion_tratamiento_datos PRIMARY KEY (id),
    CONSTRAINT fk_autorizacion_tratamiento_datos_titular FOREIGN KEY (id_titular) REFERENCES cliente (id) ON DELETE CASCADE,
    CONSTRAINT uq_autorizacion_tratamiento_datos_titular_version_politica UNIQUE (id_titular, version_politica)
);

CREATE TABLE medio_pago (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_titular INTEGER NOT NULL,
    tipo VARCHAR(10) NOT NULL,
    fecha_registro DATE NOT NULL,
    numero VARCHAR(512) NOT NULL,
    nombre_titular VARCHAR(60) NOT NULL,
    mes_vencimiento INTEGER NOT NULL,
    anio_vencimiento INTEGER NOT NULL,
    CONSTRAINT pk_medio_pago PRIMARY KEY (id),
    CONSTRAINT fk_medio_pago_titular FOREIGN KEY (id_titular) REFERENCES contratante (id) ON DELETE CASCADE,
    CONSTRAINT ck_medio_pago_tipo CHECK (tipo IN ('VISA', 'MASTERCARD', 'DINERS')),
    CONSTRAINT ck_medio_pago_nombre_titular CHECK (char_length(nombre_titular) >= 2),
    CONSTRAINT ck_medio_pago_mes_vencimiento CHECK (mes_vencimiento BETWEEN 1 AND 12),
    CONSTRAINT ck_medio_pago_anio_vencimiento CHECK (anio_vencimiento BETWEEN 2000 AND 2100)
);
CREATE INDEX ix_medio_pago_titular ON medio_pago (id_titular);

CREATE TABLE paquete_hosting (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre VARCHAR(60) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_paquete_hosting PRIMARY KEY (id),
    CONSTRAINT uq_paquete_hosting_nombre UNIQUE (nombre)
);

CREATE TABLE plan_pago (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre VARCHAR(30) NOT NULL,
    meses_periodo INTEGER NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_plan_pago PRIMARY KEY (id),
    CONSTRAINT uq_plan_pago_nombre UNIQUE (nombre),
    CONSTRAINT ck_plan_pago_meses_periodo CHECK (meses_periodo IN (1, 3, 6, 12))
);

CREATE TABLE tarifa (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_paquete INTEGER NOT NULL,
    id_plan INTEGER NOT NULL,
    valor NUMERIC(14,2) NOT NULL,
    valor_moneda CHAR(3) NOT NULL,
    fecha_vigencia DATE NOT NULL,
    CONSTRAINT pk_tarifa PRIMARY KEY (id),
    CONSTRAINT fk_tarifa_paquete FOREIGN KEY (id_paquete) REFERENCES paquete_hosting (id),
    CONSTRAINT fk_tarifa_plan FOREIGN KEY (id_plan) REFERENCES plan_pago (id),
    CONSTRAINT uq_tarifa_paquete_plan UNIQUE (id_paquete, id_plan),
    CONSTRAINT ck_tarifa_valor CHECK (valor > 0),
    CONSTRAINT ck_tarifa_valor_moneda CHECK (valor_moneda ~ '^[A-Z]{3}$')
);
CREATE INDEX ix_tarifa_plan ON tarifa (id_plan);

CREATE TABLE sitio_web (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_titular INTEGER NOT NULL,
    id_paquete INTEGER NOT NULL,
    id_plan INTEGER NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    plataforma VARCHAR(7) NOT NULL,
    estado VARCHAR(12) NOT NULL,
    fecha_contratacion DATE NOT NULL,
    fecha_proximo_cobro DATE NOT NULL,
    CONSTRAINT pk_sitio_web PRIMARY KEY (id),
    CONSTRAINT fk_sitio_web_titular FOREIGN KEY (id_titular) REFERENCES cliente (id),
    CONSTRAINT fk_sitio_web_paquete FOREIGN KEY (id_paquete) REFERENCES paquete_hosting (id),
    CONSTRAINT fk_sitio_web_plan FOREIGN KEY (id_plan) REFERENCES plan_pago (id),
    CONSTRAINT uq_sitio_web_titular_nombre UNIQUE (id_titular, nombre),
    CONSTRAINT ck_sitio_web_nombre CHECK (char_length(nombre) >= 1),
    CONSTRAINT ck_sitio_web_plataforma CHECK (plataforma IN ('WINDOWS', 'UNIX')),
    CONSTRAINT ck_sitio_web_estado CHECK (estado IN ('ACTIVO', 'SUSPENDIDO', 'DADO_DE_BAJA'))
);
CREATE INDEX ix_sitio_web_paquete ON sitio_web (id_paquete);
CREATE INDEX ix_sitio_web_plan ON sitio_web (id_plan);

CREATE TABLE dominio (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_sitio_web INTEGER NOT NULL,
    nombre VARCHAR(253) NOT NULL,
    estado VARCHAR(9) NOT NULL,
    fecha_registro DATE NOT NULL,
    fecha_vencimiento DATE NOT NULL,
    CONSTRAINT pk_dominio PRIMARY KEY (id),
    CONSTRAINT fk_dominio_sitio_web FOREIGN KEY (id_sitio_web) REFERENCES sitio_web (id),
    CONSTRAINT uq_dominio_nombre UNIQUE (nombre),
    CONSTRAINT ck_dominio_nombre CHECK (char_length(nombre) >= 4 AND nombre = lower(nombre)),
    CONSTRAINT ck_dominio_estado CHECK (estado IN ('ACTIVO', 'VENCIDO', 'CANCELADO')),
    CONSTRAINT ck_dominio_vigencia CHECK (fecha_vencimiento > fecha_registro)
);
CREATE INDEX ix_dominio_sitio_web ON dominio (id_sitio_web);

CREATE TABLE empleado (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    tipo_documento VARCHAR(9) NOT NULL,
    numero_documento VARCHAR(20) NOT NULL,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    correo VARCHAR(254) NOT NULL,
    telefono VARCHAR(16) NOT NULL,
    cargo VARCHAR(60) NOT NULL,
    area VARCHAR(60) NOT NULL,
    estado VARCHAR(8) NOT NULL,
    fecha_ingreso DATE NOT NULL,
    CONSTRAINT pk_empleado PRIMARY KEY (id),
    CONSTRAINT uq_empleado_tipo_documento_numero_documento UNIQUE (tipo_documento, numero_documento),
    CONSTRAINT uq_empleado_correo UNIQUE (correo),
    CONSTRAINT ck_empleado_tipo_documento CHECK (tipo_documento IN ('CC', 'CE', 'NIT', 'PASAPORTE')),
    CONSTRAINT ck_empleado_numero_documento CHECK (numero_documento ~ '^[A-Za-z0-9-]{5,20}$'),
    CONSTRAINT ck_empleado_nombres CHECK (char_length(nombres) >= 1),
    CONSTRAINT ck_empleado_apellidos CHECK (char_length(apellidos) >= 1),
    CONSTRAINT ck_empleado_correo CHECK (correo ~ '^[^@[:space:]]+@[^@[:space:]]+[.][^@[:space:]]+$'),
    CONSTRAINT ck_empleado_telefono CHECK (telefono ~ '^[+][1-9][0-9]{6,14}$'),
    CONSTRAINT ck_empleado_cargo CHECK (char_length(cargo) >= 1),
    CONSTRAINT ck_empleado_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
);

CREATE TABLE nivel_soporte (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    tipo VARCHAR(13) NOT NULL,
    codigo VARCHAR(5) NOT NULL,
    nombre VARCHAR(60) NOT NULL,
    indice_rotacion INTEGER NOT NULL DEFAULT 0,
    id_siguiente INTEGER,
    CONSTRAINT pk_nivel_soporte PRIMARY KEY (id),
    CONSTRAINT fk_nivel_soporte_siguiente FOREIGN KEY (id_siguiente) REFERENCES nivel_soporte (id),
    CONSTRAINT uq_nivel_soporte_siguiente UNIQUE (id_siguiente),
    CONSTRAINT uq_nivel_soporte_codigo UNIQUE (codigo),
    CONSTRAINT ck_nivel_soporte_tipo CHECK (tipo IN ('BASICO', 'INTERMEDIO', 'ESPECIALIZADO')),
    CONSTRAINT ck_nivel_soporte_indice_rotacion CHECK (indice_rotacion >= 0),
    CONSTRAINT ck_nivel_soporte_siguiente CHECK (id_siguiente <> id)
);

CREATE TABLE agente_soporte (
    id INTEGER NOT NULL,
    especialidad VARCHAR(60) NOT NULL,
    habilitado BOOLEAN NOT NULL DEFAULT TRUE,
    id_nivel INTEGER,
    CONSTRAINT pk_agente_soporte PRIMARY KEY (id),
    CONSTRAINT fk_agente_soporte_empleado FOREIGN KEY (id) REFERENCES empleado (id) ON DELETE CASCADE,
    CONSTRAINT fk_agente_soporte_nivel FOREIGN KEY (id_nivel) REFERENCES nivel_soporte (id)
);
CREATE INDEX ix_agente_soporte_nivel ON agente_soporte (id_nivel);

CREATE TABLE orden_cobro (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    numero VARCHAR(14) NOT NULL,
    fecha_generacion DATE NOT NULL,
    fecha_limite_pago DATE NOT NULL,
    estado VARCHAR(9) NOT NULL,
    id_pagador INTEGER NOT NULL,
    CONSTRAINT pk_orden_cobro PRIMARY KEY (id),
    CONSTRAINT fk_orden_cobro_pagador FOREIGN KEY (id_pagador) REFERENCES contratante (id),
    CONSTRAINT uq_orden_cobro_numero UNIQUE (numero),
    CONSTRAINT ck_orden_cobro_numero CHECK (numero ~ '^OC-[0-9]{4}-[0-9]{6}$'),
    CONSTRAINT ck_orden_cobro_estado CHECK (estado IN ('PENDIENTE', 'PAGADA', 'ANULADA')),
    CONSTRAINT ck_orden_cobro_fechas CHECK (fecha_limite_pago >= fecha_generacion)
);
CREATE INDEX ix_orden_cobro_pagador ON orden_cobro (id_pagador);

CREATE TABLE linea_cobro (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_orden INTEGER NOT NULL,
    concepto VARCHAR(150) NOT NULL,
    periodo_inicio DATE NOT NULL,
    periodo_fin DATE NOT NULL,
    valor NUMERIC(14,2) NOT NULL,
    valor_moneda CHAR(3) NOT NULL,
    id_sitio_web INTEGER NOT NULL,
    CONSTRAINT pk_linea_cobro PRIMARY KEY (id),
    CONSTRAINT fk_linea_cobro_orden FOREIGN KEY (id_orden) REFERENCES orden_cobro (id) ON DELETE CASCADE,
    CONSTRAINT fk_linea_cobro_sitio_web FOREIGN KEY (id_sitio_web) REFERENCES sitio_web (id),
    CONSTRAINT ck_linea_cobro_periodo CHECK (periodo_fin >= periodo_inicio),
    CONSTRAINT ck_linea_cobro_valor CHECK (valor >= 0),
    CONSTRAINT ck_linea_cobro_valor_moneda CHECK (valor_moneda ~ '^[A-Z]{3}$')
);
CREATE INDEX ix_linea_cobro_orden ON linea_cobro (id_orden);
CREATE INDEX ix_linea_cobro_sitio_web ON linea_cobro (id_sitio_web);

CREATE TABLE pago (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_orden INTEGER NOT NULL,
    fecha_hora TIMESTAMP WITH TIME ZONE NOT NULL,
    monto NUMERIC(14,2) NOT NULL,
    monto_moneda CHAR(3) NOT NULL,
    referencia_transaccion VARCHAR(64) NOT NULL,
    descripcion_medio_pago VARCHAR(40) NOT NULL,
    estado VARCHAR(15) NOT NULL,
    codigo_autorizacion VARCHAR(20),
    codigo_respuesta VARCHAR(10),
    numero_comprobante VARCHAR(30),
    CONSTRAINT pk_pago PRIMARY KEY (id),
    CONSTRAINT fk_pago_orden FOREIGN KEY (id_orden) REFERENCES orden_cobro (id) ON DELETE CASCADE,
    CONSTRAINT uq_pago_referencia_transaccion UNIQUE (referencia_transaccion),
    CONSTRAINT ck_pago_monto CHECK (monto > 0),
    CONSTRAINT ck_pago_monto_moneda CHECK (monto_moneda ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_pago_estado CHECK (estado IN ('EN_VERIFICACION', 'APROBADO', 'RECHAZADO')),
    CONSTRAINT ck_pago_aprobado CHECK (estado <> 'APROBADO' OR (codigo_autorizacion IS NOT NULL AND numero_comprobante IS NOT NULL))
);
CREATE INDEX ix_pago_orden ON pago (id_orden);

CREATE TABLE registrador (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre VARCHAR(80) NOT NULL,
    url_recepcion VARCHAR(255) NOT NULL,
    referencia_credencial VARCHAR(100) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_registrador PRIMARY KEY (id),
    CONSTRAINT uq_registrador_nombre UNIQUE (nombre),
    CONSTRAINT ck_registrador_url_recepcion CHECK (url_recepcion ~ '^https://')
);

CREATE TABLE registrador_extension (
    id_registrador INTEGER NOT NULL,
    extension VARCHAR(30) NOT NULL,
    CONSTRAINT pk_registrador_extension PRIMARY KEY (id_registrador, extension),
    CONSTRAINT fk_registrador_extension_registrador FOREIGN KEY (id_registrador) REFERENCES registrador (id) ON DELETE CASCADE,
    CONSTRAINT ck_registrador_extension_extension CHECK (extension ~ '^[.][a-z0-9.-]+$')
);

CREATE TABLE solicitud_dominio (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    numero VARCHAR(14) NOT NULL,
    tipo VARCHAR(13) NOT NULL,
    nombre_dominio VARCHAR(253) NOT NULL,
    periodo_anios INTEGER NOT NULL,
    codigo_autorizacion_transferencia VARCHAR(50),
    estado VARCHAR(10) NOT NULL,
    fecha_solicitud TIMESTAMP WITH TIME ZONE NOT NULL,
    fecha_envio TIMESTAMP WITH TIME ZONE,
    acuse_recibo VARCHAR(100),
    fecha_respuesta TIMESTAMP WITH TIME ZONE,
    codigo_respuesta VARCHAR(20),
    mensaje_respuesta VARCHAR(1000),
    id_solicitante INTEGER NOT NULL,
    id_sitio_web INTEGER NOT NULL,
    id_registrador INTEGER NOT NULL,
    id_dominio_resultante INTEGER,
    CONSTRAINT pk_solicitud_dominio PRIMARY KEY (id),
    CONSTRAINT fk_solicitud_dominio_solicitante FOREIGN KEY (id_solicitante) REFERENCES cliente (id),
    CONSTRAINT fk_solicitud_dominio_sitio_web FOREIGN KEY (id_sitio_web) REFERENCES sitio_web (id),
    CONSTRAINT fk_solicitud_dominio_registrador FOREIGN KEY (id_registrador) REFERENCES registrador (id),
    CONSTRAINT fk_solicitud_dominio_dominio_resultante FOREIGN KEY (id_dominio_resultante) REFERENCES dominio (id),
    CONSTRAINT uq_solicitud_dominio_dominio_resultante UNIQUE (id_dominio_resultante),
    CONSTRAINT uq_solicitud_dominio_numero UNIQUE (numero),
    CONSTRAINT ck_solicitud_dominio_numero CHECK (numero ~ '^SD-[0-9]{4}-[0-9]{6}$'),
    CONSTRAINT ck_solicitud_dominio_tipo CHECK (tipo IN ('REGISTRO', 'TRANSFERENCIA')),
    CONSTRAINT ck_solicitud_dominio_nombre_dominio CHECK (char_length(nombre_dominio) >= 4 AND nombre_dominio = lower(nombre_dominio)),
    CONSTRAINT ck_solicitud_dominio_periodo_anios CHECK (periodo_anios BETWEEN 1 AND 10),
    CONSTRAINT ck_solicitud_dominio_estado CHECK (estado IN ('REGISTRADA', 'ENVIADA', 'EN_TRAMITE', 'APROBADA', 'RECHAZADA')),
    CONSTRAINT ck_solicitud_dominio_transferencia CHECK (tipo <> 'TRANSFERENCIA' OR codigo_autorizacion_transferencia IS NOT NULL)
);
CREATE INDEX ix_solicitud_dominio_solicitante ON solicitud_dominio (id_solicitante);
CREATE INDEX ix_solicitud_dominio_sitio_web ON solicitud_dominio (id_sitio_web);
CREATE INDEX ix_solicitud_dominio_registrador ON solicitud_dominio (id_registrador);

CREATE TABLE contacto_dominio (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_solicitud INTEGER NOT NULL,
    tipo VARCHAR(14) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    organizacion VARCHAR(120),
    correo VARCHAR(254) NOT NULL,
    telefono VARCHAR(16) NOT NULL,
    direccion_linea VARCHAR(150) NOT NULL,
    direccion_ciudad VARCHAR(80) NOT NULL,
    direccion_region VARCHAR(80) NOT NULL,
    direccion_codigo_postal VARCHAR(10),
    direccion_codigo_pais CHAR(2) NOT NULL,
    CONSTRAINT pk_contacto_dominio PRIMARY KEY (id),
    CONSTRAINT fk_contacto_dominio_solicitud FOREIGN KEY (id_solicitud) REFERENCES solicitud_dominio (id) ON DELETE CASCADE,
    CONSTRAINT uq_contacto_dominio_solicitud_tipo UNIQUE (id_solicitud, tipo),
    CONSTRAINT ck_contacto_dominio_tipo CHECK (tipo IN ('TITULAR', 'ADMINISTRATIVO', 'TECNICO', 'FACTURACION')),
    CONSTRAINT ck_contacto_dominio_nombre CHECK (char_length(nombre) >= 1),
    CONSTRAINT ck_contacto_dominio_correo CHECK (correo ~ '^[^@[:space:]]+@[^@[:space:]]+[.][^@[:space:]]+$'),
    CONSTRAINT ck_contacto_dominio_telefono CHECK (telefono ~ '^[+][1-9][0-9]{6,14}$'),
    CONSTRAINT ck_contacto_dominio_direccion_linea CHECK (char_length(direccion_linea) >= 5),
    CONSTRAINT ck_contacto_dominio_direccion_ciudad CHECK (char_length(direccion_ciudad) >= 2),
    CONSTRAINT ck_contacto_dominio_direccion_region CHECK (char_length(direccion_region) >= 2),
    CONSTRAINT ck_contacto_dominio_direccion_codigo_pais CHECK (direccion_codigo_pais ~ '^[A-Z]{2}$')
);

CREATE TABLE liquidacion_comision (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    numero VARCHAR(12) NOT NULL,
    periodo_inicio DATE NOT NULL,
    periodo_fin DATE NOT NULL,
    numero_dominios INTEGER NOT NULL,
    base_comision NUMERIC(14,2) NOT NULL,
    base_comision_moneda CHAR(3) NOT NULL,
    categoria_aplicada VARCHAR(7),
    tasa_aplicada NUMERIC(5,4),
    valor_comision NUMERIC(14,2),
    valor_comision_moneda CHAR(3),
    estado VARCHAR(13) NOT NULL,
    fecha_generacion DATE NOT NULL,
    fecha_aprobacion DATE,
    id_distribuidor INTEGER NOT NULL,
    id_aprobador INTEGER,
    CONSTRAINT pk_liquidacion_comision PRIMARY KEY (id),
    CONSTRAINT fk_liquidacion_comision_distribuidor FOREIGN KEY (id_distribuidor) REFERENCES distribuidor (id),
    CONSTRAINT fk_liquidacion_comision_aprobador FOREIGN KEY (id_aprobador) REFERENCES empleado (id),
    CONSTRAINT uq_liquidacion_comision_numero UNIQUE (numero),
    CONSTRAINT uq_liquidacion_comision_distribuidor_periodo_inicio UNIQUE (id_distribuidor, periodo_inicio),
    CONSTRAINT ck_liquidacion_comision_numero CHECK (numero ~ '^LQ-[0-9]{4}-[0-9]{4}$'),
    CONSTRAINT ck_liquidacion_comision_periodo CHECK (periodo_fin >= periodo_inicio),
    CONSTRAINT ck_liquidacion_comision_numero_dominios CHECK (numero_dominios >= 0),
    CONSTRAINT ck_liquidacion_comision_base_comision CHECK (base_comision >= 0),
    CONSTRAINT ck_liquidacion_comision_base_comision_moneda CHECK (base_comision_moneda ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_liquidacion_comision_categoria_aplicada CHECK (categoria_aplicada IN ('BASICO', 'PREMIUM')),
    CONSTRAINT ck_liquidacion_comision_tasa_aplicada CHECK (tasa_aplicada > 0 AND tasa_aplicada < 1),
    CONSTRAINT ck_liquidacion_comision_valor_comision CHECK (valor_comision >= 0),
    CONSTRAINT ck_liquidacion_comision_valor_comision_moneda CHECK (valor_comision_moneda ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_liquidacion_comision_estado CHECK (estado IN ('CONTABILIZADA', 'CALCULADA', 'APROBADA', 'GIRADA', 'ANULADA')),
    CONSTRAINT ck_liquidacion_comision_calculo CHECK (estado IN ('CONTABILIZADA', 'ANULADA') OR (categoria_aplicada IS NOT NULL AND tasa_aplicada IS NOT NULL AND valor_comision IS NOT NULL)),
    CONSTRAINT ck_liquidacion_comision_aprobacion CHECK (estado NOT IN ('APROBADA', 'GIRADA') OR (id_aprobador IS NOT NULL AND fecha_aprobacion IS NOT NULL))
);
CREATE INDEX ix_liquidacion_comision_aprobador ON liquidacion_comision (id_aprobador);

CREATE TABLE cheque (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_liquidacion INTEGER NOT NULL,
    consecutivo VARCHAR(20) NOT NULL,
    beneficiario VARCHAR(120) NOT NULL,
    valor NUMERIC(14,2) NOT NULL,
    valor_moneda CHAR(3) NOT NULL,
    fecha_giro DATE NOT NULL,
    estado VARCHAR(9) NOT NULL,
    fecha_estado DATE NOT NULL,
    CONSTRAINT pk_cheque PRIMARY KEY (id),
    CONSTRAINT fk_cheque_liquidacion FOREIGN KEY (id_liquidacion) REFERENCES liquidacion_comision (id) ON DELETE CASCADE,
    CONSTRAINT uq_cheque_liquidacion UNIQUE (id_liquidacion),
    CONSTRAINT uq_cheque_consecutivo UNIQUE (consecutivo),
    CONSTRAINT ck_cheque_valor CHECK (valor > 0),
    CONSTRAINT ck_cheque_valor_moneda CHECK (valor_moneda ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_cheque_estado CHECK (estado IN ('GIRADO', 'ENVIADO', 'ENTREGADO', 'COBRADO', 'ANULADO')),
    CONSTRAINT ck_cheque_fecha_estado CHECK (fecha_estado >= fecha_giro)
);

CREATE TABLE categoria_problema (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre VARCHAR(60) NOT NULL,
    descripcion VARCHAR(300) NOT NULL,
    prioridad_sugerida VARCHAR(7) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    id_nivel_inicial INTEGER NOT NULL,
    CONSTRAINT pk_categoria_problema PRIMARY KEY (id),
    CONSTRAINT fk_categoria_problema_nivel_inicial FOREIGN KEY (id_nivel_inicial) REFERENCES nivel_soporte (id),
    CONSTRAINT uq_categoria_problema_nombre UNIQUE (nombre),
    CONSTRAINT ck_categoria_problema_nombre CHECK (char_length(nombre) >= 1),
    CONSTRAINT ck_categoria_problema_prioridad_sugerida CHECK (prioridad_sugerida IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA'))
);
CREATE INDEX ix_categoria_problema_nivel_inicial ON categoria_problema (id_nivel_inicial);

CREATE TABLE ticket (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    consecutivo VARCHAR(14) NOT NULL,
    descripcion VARCHAR(2000) NOT NULL,
    prioridad VARCHAR(7) NOT NULL,
    estado VARCHAR(8) NOT NULL,
    fecha_apertura TIMESTAMP WITH TIME ZONE NOT NULL,
    fecha_cierre TIMESTAMP WITH TIME ZONE,
    solucion VARCHAR(2000),
    id_reportado_por INTEGER NOT NULL,
    id_sitio_afectado INTEGER NOT NULL,
    id_categoria INTEGER NOT NULL,
    id_nivel_actual INTEGER,
    id_agente_asignado INTEGER,
    CONSTRAINT pk_ticket PRIMARY KEY (id),
    CONSTRAINT fk_ticket_reportado_por FOREIGN KEY (id_reportado_por) REFERENCES contratante (id),
    CONSTRAINT fk_ticket_sitio_afectado FOREIGN KEY (id_sitio_afectado) REFERENCES sitio_web (id),
    CONSTRAINT fk_ticket_categoria FOREIGN KEY (id_categoria) REFERENCES categoria_problema (id),
    CONSTRAINT fk_ticket_nivel_actual FOREIGN KEY (id_nivel_actual) REFERENCES nivel_soporte (id),
    CONSTRAINT fk_ticket_agente_asignado FOREIGN KEY (id_agente_asignado) REFERENCES agente_soporte (id),
    CONSTRAINT uq_ticket_consecutivo UNIQUE (consecutivo),
    CONSTRAINT ck_ticket_consecutivo CHECK (consecutivo ~ '^TK-[0-9]{4}-[0-9]{6}$'),
    CONSTRAINT ck_ticket_descripcion CHECK (char_length(descripcion) >= 10),
    CONSTRAINT ck_ticket_prioridad CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    CONSTRAINT ck_ticket_estado CHECK (estado IN ('ABIERTO', 'ASIGNADO', 'ESCALADO', 'RESUELTO', 'CERRADO')),
    CONSTRAINT ck_ticket_cierre CHECK (estado <> 'CERRADO' OR (fecha_cierre IS NOT NULL AND solucion IS NOT NULL))
);
CREATE INDEX ix_ticket_reportado_por ON ticket (id_reportado_por);
CREATE INDEX ix_ticket_sitio_afectado ON ticket (id_sitio_afectado);
CREATE INDEX ix_ticket_categoria ON ticket (id_categoria);
CREATE INDEX ix_ticket_nivel_actual ON ticket (id_nivel_actual);
CREATE INDEX ix_ticket_agente_asignado ON ticket (id_agente_asignado);

CREATE TABLE seguimiento_ticket (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_ticket INTEGER NOT NULL,
    fecha_hora TIMESTAMP WITH TIME ZONE NOT NULL,
    tipo VARCHAR(12) NOT NULL,
    descripcion VARCHAR(2000) NOT NULL,
    registrado_por VARCHAR(254) NOT NULL,
    CONSTRAINT pk_seguimiento_ticket PRIMARY KEY (id),
    CONSTRAINT fk_seguimiento_ticket_ticket FOREIGN KEY (id_ticket) REFERENCES ticket (id) ON DELETE CASCADE,
    CONSTRAINT ck_seguimiento_ticket_tipo CHECK (tipo IN ('ACCION', 'COMUNICACION', 'ESCALAMIENTO', 'CIERRE')),
    CONSTRAINT ck_seguimiento_ticket_descripcion CHECK (char_length(descripcion) >= 1)
);
CREATE INDEX ix_seguimiento_ticket_ticket ON seguimiento_ticket (id_ticket);

CREATE TABLE lote_migracion (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre_archivo_origen VARCHAR(255) NOT NULL,
    fecha_carga TIMESTAMP WITH TIME ZONE NOT NULL,
    estado VARCHAR(11) NOT NULL,
    total_leidos INTEGER NOT NULL DEFAULT 0,
    total_consolidados INTEGER NOT NULL DEFAULT 0,
    ultimo_registro_procesado INTEGER NOT NULL DEFAULT 0,
    fecha_consolidacion TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_lote_migracion PRIMARY KEY (id),
    CONSTRAINT ck_lote_migracion_estado CHECK (estado IN ('CARGADO', 'VALIDADO', 'CONSOLIDADO', 'CANCELADO')),
    CONSTRAINT ck_lote_migracion_total_leidos CHECK (total_leidos >= 0),
    CONSTRAINT ck_lote_migracion_total_consolidados CHECK (total_consolidados >= 0),
    CONSTRAINT ck_lote_migracion_ultimo_registro_procesado CHECK (ultimo_registro_procesado >= 0),
    CONSTRAINT ck_lote_migracion_totales CHECK (total_consolidados <= total_leidos)
);

CREATE TABLE registro_legado (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_lote INTEGER NOT NULL,
    numero_linea INTEGER NOT NULL,
    tipo VARCHAR(16) NOT NULL,
    clave_legada VARCHAR(100) NOT NULL,
    contenido TEXT NOT NULL,
    clasificacion VARCHAR(12) NOT NULL,
    consolidado BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_registro_legado PRIMARY KEY (id),
    CONSTRAINT fk_registro_legado_lote FOREIGN KEY (id_lote) REFERENCES lote_migracion (id) ON DELETE CASCADE,
    CONSTRAINT uq_registro_legado_lote_numero_linea UNIQUE (id_lote, numero_linea),
    CONSTRAINT ck_registro_legado_numero_linea CHECK (numero_linea >= 1),
    CONSTRAINT ck_registro_legado_tipo CHECK (tipo IN ('CLIENTE', 'SITIO_WEB', 'DOMINIO', 'MEDIO_PAGO', 'CONTRATO_HOSTING')),
    CONSTRAINT ck_registro_legado_clasificacion CHECK (clasificacion IN ('SIN_VALIDAR', 'CONFIABLE', 'DUDOSO', 'NO_CONFIABLE'))
);

CREATE TABLE regla_validacion (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    tipo VARCHAR(22) NOT NULL,
    codigo VARCHAR(20) NOT NULL,
    descripcion VARCHAR(300) NOT NULL,
    clasificacion_si_falla VARCHAR(12) NOT NULL,
    CONSTRAINT pk_regla_validacion PRIMARY KEY (id),
    CONSTRAINT uq_regla_validacion_codigo UNIQUE (codigo),
    CONSTRAINT ck_regla_validacion_tipo CHECK (tipo IN ('INTEGRIDAD_REFERENCIAL', 'VIGENCIA_PAQUETE', 'CONSISTENCIA_PLAN', 'VALIDEZ_MEDIO_PAGO')),
    CONSTRAINT ck_regla_validacion_clasificacion_si_falla CHECK (clasificacion_si_falla IN ('DUDOSO', 'NO_CONFIABLE'))
);

CREATE TABLE inconsistencia (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_registro INTEGER NOT NULL,
    id_regla INTEGER NOT NULL,
    detalle VARCHAR(500) NOT NULL,
    CONSTRAINT pk_inconsistencia PRIMARY KEY (id),
    CONSTRAINT fk_inconsistencia_registro FOREIGN KEY (id_registro) REFERENCES registro_legado (id) ON DELETE CASCADE,
    CONSTRAINT fk_inconsistencia_regla FOREIGN KEY (id_regla) REFERENCES regla_validacion (id)
);
CREATE INDEX ix_inconsistencia_registro ON inconsistencia (id_registro);
CREATE INDEX ix_inconsistencia_regla ON inconsistencia (id_regla);

CREATE TABLE rol (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre VARCHAR(40) NOT NULL,
    descripcion VARCHAR(200) NOT NULL,
    id_rol_padre INTEGER,
    CONSTRAINT pk_rol PRIMARY KEY (id),
    CONSTRAINT fk_rol_rol_padre FOREIGN KEY (id_rol_padre) REFERENCES rol (id),
    CONSTRAINT uq_rol_nombre UNIQUE (nombre),
    CONSTRAINT ck_rol_nombre CHECK (nombre ~ '^[A-Z_]+$'),
    CONSTRAINT ck_rol_padre CHECK (id_rol_padre <> id)
);
CREATE INDEX ix_rol_rol_padre ON rol (id_rol_padre);

CREATE TABLE permiso (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    codigo VARCHAR(60) NOT NULL,
    descripcion VARCHAR(200) NOT NULL,
    modulo CHAR(6) NOT NULL,
    CONSTRAINT pk_permiso PRIMARY KEY (id),
    CONSTRAINT uq_permiso_codigo UNIQUE (codigo),
    CONSTRAINT ck_permiso_codigo CHECK (codigo ~ '^MOD0[1-9][.][A-Z_]+$'),
    CONSTRAINT ck_permiso_modulo CHECK (modulo ~ '^MOD-0[1-9]$'),
    CONSTRAINT ck_permiso_modulo_codigo CHECK (replace(modulo, '-', '') = split_part(codigo, '.', 1))
);

CREATE TABLE rol_permiso (
    id_rol INTEGER NOT NULL,
    id_permiso INTEGER NOT NULL,
    CONSTRAINT pk_rol_permiso PRIMARY KEY (id_rol, id_permiso),
    CONSTRAINT fk_rol_permiso_rol FOREIGN KEY (id_rol) REFERENCES rol (id) ON DELETE CASCADE,
    CONSTRAINT fk_rol_permiso_permiso FOREIGN KEY (id_permiso) REFERENCES permiso (id) ON DELETE CASCADE
);
CREATE INDEX ix_rol_permiso_permiso ON rol_permiso (id_permiso);

CREATE TABLE cuenta_usuario (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre_usuario VARCHAR(254) NOT NULL,
    hash_contrasenia VARCHAR(255) NOT NULL,
    sal VARCHAR(64) NOT NULL,
    estado VARCHAR(9) NOT NULL,
    intentos_fallidos INTEGER NOT NULL DEFAULT 0,
    fecha_ultimo_acceso TIMESTAMP WITH TIME ZONE,
    fecha_bloqueo TIMESTAMP WITH TIME ZONE NULL,
    id_titular_contratante INTEGER,
    id_titular_empleado INTEGER,
    CONSTRAINT pk_cuenta_usuario PRIMARY KEY (id),
    CONSTRAINT fk_cuenta_usuario_titular_contratante FOREIGN KEY (id_titular_contratante) REFERENCES contratante (id),
    CONSTRAINT fk_cuenta_usuario_titular_empleado FOREIGN KEY (id_titular_empleado) REFERENCES empleado (id),
    CONSTRAINT uq_cuenta_usuario_titular_contratante UNIQUE (id_titular_contratante),
    CONSTRAINT uq_cuenta_usuario_titular_empleado UNIQUE (id_titular_empleado),
    CONSTRAINT uq_cuenta_usuario_nombre_usuario UNIQUE (nombre_usuario),
    CONSTRAINT ck_cuenta_usuario_nombre_usuario CHECK (nombre_usuario ~ '^[^@[:space:]]+@[^@[:space:]]+[.][^@[:space:]]+$'),
    CONSTRAINT ck_cuenta_usuario_estado CHECK (estado IN ('ACTIVA', 'BLOQUEADA', 'INACTIVA')),
    CONSTRAINT ck_cuenta_usuario_intentos_fallidos CHECK (intentos_fallidos BETWEEN 0 AND 5),
    CONSTRAINT ck_cuenta_usuario_titular_xor CHECK ((id_titular_contratante IS NULL) <> (id_titular_empleado IS NULL)),
    CONSTRAINT ck_cuenta_usuario_bloqueo CHECK (intentos_fallidos < 5 OR estado = 'BLOQUEADA')
);

CREATE TABLE cuenta_rol (
    id_cuenta INTEGER NOT NULL,
    id_rol INTEGER NOT NULL,
    CONSTRAINT pk_cuenta_rol PRIMARY KEY (id_cuenta, id_rol),
    CONSTRAINT fk_cuenta_rol_cuenta FOREIGN KEY (id_cuenta) REFERENCES cuenta_usuario (id) ON DELETE CASCADE,
    CONSTRAINT fk_cuenta_rol_rol FOREIGN KEY (id_rol) REFERENCES rol (id)
);
CREATE INDEX ix_cuenta_rol_rol ON cuenta_rol (id_rol);

CREATE TABLE sesion (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_cuenta INTEGER NOT NULL,
    identificador VARCHAR(128) NOT NULL,
    inicio TIMESTAMP WITH TIME ZONE NOT NULL,
    vencimiento TIMESTAMP WITH TIME ZONE NOT NULL,
    cierre TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_sesion PRIMARY KEY (id),
    CONSTRAINT fk_sesion_cuenta FOREIGN KEY (id_cuenta) REFERENCES cuenta_usuario (id) ON DELETE CASCADE,
    CONSTRAINT uq_sesion_identificador UNIQUE (identificador),
    CONSTRAINT ck_sesion_vencimiento CHECK (vencimiento > inicio)
);
CREATE INDEX ix_sesion_cuenta ON sesion (id_cuenta);

CREATE TABLE token_recuperacion (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    id_cuenta INTEGER NOT NULL,
    valor_hash VARCHAR(128) NOT NULL,
    fecha_expiracion TIMESTAMP WITH TIME ZONE NOT NULL,
    usado BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_token_recuperacion PRIMARY KEY (id),
    CONSTRAINT fk_token_recuperacion_cuenta FOREIGN KEY (id_cuenta) REFERENCES cuenta_usuario (id) ON DELETE CASCADE,
    CONSTRAINT uq_token_recuperacion_valor_hash UNIQUE (valor_hash)
);
CREATE INDEX ix_token_recuperacion_cuenta ON token_recuperacion (id_cuenta);

CREATE TABLE registro_auditoria (
    id INTEGER GENERATED ALWAYS AS IDENTITY,
    fecha_hora_utc TIMESTAMP WITH TIME ZONE NOT NULL,
    nombre_usuario VARCHAR(254) NOT NULL,
    rol VARCHAR(40) NOT NULL,
    operacion VARCHAR(60) NOT NULL,
    resultado VARCHAR(24) NOT NULL,
    detalle VARCHAR(1000) NOT NULL,
    CONSTRAINT pk_registro_auditoria PRIMARY KEY (id),
    CONSTRAINT ck_registro_auditoria_resultado CHECK (resultado IN ('EXITOSA', 'FALLIDA', 'PENDIENTE_SINCRONIZACION'))
);
