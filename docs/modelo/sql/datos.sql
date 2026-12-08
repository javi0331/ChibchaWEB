SET client_encoding TO 'UTF8';
SET search_path TO chibchaweb;

INSERT INTO paquete_hosting (id, nombre, descripcion, activo) OVERRIDING SYSTEM VALUE VALUES
(1, 'Chibcha-Plata', 'Sitios personales y emprendimientos pequeños: 10 GB de almacenamiento, 5 cuentas de correo y certificado SSL.', TRUE),
(2, 'Chibcha-Oro', 'Pymes con tienda en línea y correo corporativo: 50 GB de almacenamiento, 25 cuentas de correo y copias de seguridad diarias.', TRUE),
(3, 'Chibcha-Platino', 'Alto tráfico, más recursos y soporte prioritario: 200 GB de almacenamiento, correo ilimitado y base de datos dedicada.', TRUE);

INSERT INTO plan_pago (id, nombre, meses_periodo, activo) OVERRIDING SYSTEM VALUE VALUES
(1, 'Mensual', 1, TRUE),
(2, 'Trimestral', 3, TRUE),
(3, 'Semestral', 6, TRUE),
(4, 'Anual', 12, TRUE);

INSERT INTO tarifa (id, id_paquete, id_plan, valor, valor_moneda, fecha_vigencia) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 1, 29900, 'COP', '2026-01-01'),
(2, 1, 2, 84900, 'COP', '2026-01-01'),
(3, 1, 3, 161900, 'COP', '2026-01-01'),
(4, 1, 4, 299900, 'COP', '2026-01-01'),
(5, 2, 1, 49900, 'COP', '2026-01-01'),
(6, 2, 2, 139900, 'COP', '2026-01-01'),
(7, 2, 3, 269900, 'COP', '2026-01-01'),
(8, 2, 4, 499900, 'COP', '2026-01-01'),
(9, 3, 1, 79900, 'COP', '2026-01-01'),
(10, 3, 2, 224900, 'COP', '2026-01-01'),
(11, 3, 3, 429900, 'COP', '2026-01-01'),
(12, 3, 4, 799900, 'COP', '2026-01-01');

INSERT INTO nivel_soporte (id, tipo, codigo, nombre, indice_rotacion, id_siguiente) OVERRIDING SYSTEM VALUE VALUES
(3, 'ESPECIALIZADO', 'N3', 'Especializado', 0, NULL),
(2, 'INTERMEDIO', 'N2', 'Intermedio', 0, 3),
(1, 'BASICO', 'N1', 'Básico', 1, 2);

INSERT INTO categoria_problema (id, nombre, descripcion, prioridad_sugerida, activa, id_nivel_inicial) OVERRIDING SYSTEM VALUE VALUES
(1, 'Correo', 'Cuentas de correo que no envían o no reciben mensajes.', 'MEDIA', TRUE, 1),
(2, 'Facturación y pagos', 'Dudas sobre cobros, órdenes y comprobantes.', 'BAJA', TRUE, 1),
(3, 'DNS y dominios', 'El dominio no apunta al sitio o no resuelve.', 'ALTA', TRUE, 2),
(4, 'Base de datos', 'Errores de conexión o lentitud en la base de datos del sitio.', 'ALTA', TRUE, 2),
(5, 'Sitio caído', 'El sitio no responde para ningún visitante.', 'CRITICA', TRUE, 3),
(6, 'Seguridad', 'Sitio comprometido, malware o accesos no autorizados.', 'CRITICA', TRUE, 3);

INSERT INTO empleado (id, tipo_documento, numero_documento, nombres, apellidos, correo, telefono, cargo, area, estado, fecha_ingreso) OVERRIDING SYSTEM VALUE VALUES
(1, 'CC', '1052387741', 'Andrés Felipe', 'Pinto Cárdenas', 'andres.pinto@chibchaweb.co', '+573114567890', 'Asesor comercial', 'Comercial', 'ACTIVO', '2024-02-12'),
(2, 'CC', '1049632158', 'María José', 'López Rojas', 'maria.lopez@chibchaweb.co', '+573127894561', 'Analista de cobros', 'Financiera', 'ACTIVO', '2023-07-03'),
(3, 'CC', '1057123498', 'Sofía', 'Vargas Niño', 'sofia.vargas@chibchaweb.co', '+573135550123', 'Administradora de sistemas', 'Tecnología', 'ACTIVO', '2022-01-17'),
(4, 'CC', '1057896321', 'Carlos Andrés', 'Rincón Pérez', 'carlos.rincon@chibchaweb.co', '+573109876543', 'Agente de soporte', 'Soporte técnico', 'ACTIVO', '2026-08-03'),
(5, 'CC', '1053214876', 'Diana Carolina', 'Torres Mesa', 'diana.torres@chibchaweb.co', '+573156781234', 'Agente de soporte', 'Soporte técnico', 'ACTIVO', '2025-03-10'),
(6, 'CE', 'E4419872', 'Julián', 'Mesa Ordóñez', 'julian.mesa@chibchaweb.co', '+573168889900', 'Ingeniero de infraestructura', 'Soporte técnico', 'ACTIVO', '2021-09-01');

INSERT INTO agente_soporte (id, especialidad, habilitado, id_nivel) VALUES
(4, 'DNS y correo', TRUE, 2),
(5, 'Correo', TRUE, 1),
(6, 'Servidores y bases de datos', TRUE, 3);

INSERT INTO contratante (id, tipo_documento, numero_documento, correo, telefono, direccion_linea, direccion_ciudad, direccion_region, direccion_codigo_postal, direccion_codigo_pais, estado, fecha_registro) OVERRIDING SYSTEM VALUE VALUES
(1, 'NIT', '901234567-8', 'contacto@tecnored.co', '+576017452200', 'Carrera 7 # 72-41, oficina 501', 'Bogotá D.C.', 'Bogotá D.C.', '110231', 'CO', 'ACTIVO', '2024-05-20'),
(2, 'NIT', '900876543-2', 'gerencia@redandina.com.co', '+576087701122', 'Calle 19 # 9-35, local 2', 'Tunja', 'Boyacá', '150001', 'CO', 'ACTIVO', '2025-01-14'),
(3, 'NIT', '901555321-6', 'info@hostingllanos.co', '+576086624455', 'Carrera 33 # 38-20', 'Villavicencio', 'Meta', '500001', 'CO', 'ACTIVO', '2025-06-02'),
(4, 'NIT', '900112233-4', 'ventas@pacificodigital.co', '+576024889911', 'Avenida 6N # 23-45', 'Cali', 'Valle del Cauca', '760045', 'CO', 'ACTIVO', '2023-11-08'),
(5, 'NIT', '901998877-1', 'hola@webnorte.co', '+576053334455', 'Calle 72 # 54-120', 'Barranquilla', 'Atlántico', '080001', 'CO', 'ACTIVO', '2026-03-23'),
(6, 'CC', '1020345678', 'laura.gomez@correo.co', '+573001234567', 'Calle 11 # 10-24, barrio Centro', 'Sogamoso', 'Boyacá', '152210', 'CO', 'ACTIVO', '2025-09-15'),
(7, 'CC', '1018765432', 'valeria.gomez@correo.co', '+573205551234', 'Carrera 15 # 93-60, apto 402', 'Bogotá D.C.', 'Bogotá D.C.', '110221', 'CO', 'ACTIVO', '2026-02-01'),
(8, 'CC', '79456123', 'pedro.saenz@correo.co', '+573014445566', 'Transversal 5 # 12-08', 'Duitama', 'Boyacá', NULL, 'CO', 'ACTIVO', '2025-11-30'),
(9, 'PASAPORTE', 'A07734521', 'amina.okafor@correo.ng', '+2348031234567', '14 Adeola Odeku Street, Victoria Island', 'Lagos', 'Lagos', '101241', 'NG', 'ACTIVO', '2026-06-18'),
(10, 'CC', '1098223344', 'ricardo.paez@correo.co', '+573187776655', 'Calle 4 # 6-15', 'Nobsa', 'Boyacá', NULL, 'CO', 'INACTIVO', '2024-04-04');

INSERT INTO distribuidor (id, razon_social, nombre_contacto, beneficiario_cheque, categoria, fecha_vigencia_categoria) VALUES
(1, 'TecnoRed S.A.S.', 'Andrea Castillo', 'TecnoRed S.A.S.', 'PREMIUM', '2025-08-01'),
(2, 'RedAndina Ltda.', 'Jorge Quintero', 'RedAndina Ltda.', 'BASICO', '2025-01-14'),
(3, 'Hosting Llanos S.A.S.', 'Natalia Parra', 'Hosting Llanos S.A.S.', 'BASICO', '2025-06-02'),
(4, 'Pacífico Digital S.A.S.', 'Esteban Mosquera', 'Pacífico Digital S.A.S.', 'PREMIUM', '2024-10-01'),
(5, 'Web Norte S.A.S.', 'Camila Barrios', 'Web Norte S.A.S.', 'BASICO', '2026-03-23');

INSERT INTO cliente (id, nombres, apellidos, id_distribuidor) VALUES
(6, 'Laura Marcela', 'Gómez Ruiz', NULL),
(7, 'Valeria', 'Gómez Andrade', NULL),
(8, 'Pedro', 'Sáenz Mora', 1),
(9, 'Amina', 'Okafor', 4),
(10, 'Ricardo', 'Páez Lemus', NULL);

INSERT INTO autorizacion_tratamiento_datos (id, id_titular, version_politica, fecha_aceptacion) OVERRIDING SYSTEM VALUE VALUES
(1, 6, '2025.2', '2025-09-15 14:22:10+00'),
(2, 6, '2026.1', '2026-01-20 09:05:44+00'),
(3, 7, '2026.1', '2026-02-01 16:40:02+00'),
(4, 8, '2025.2', '2025-11-30 11:18:37+00'),
(5, 9, '2026.1', '2026-06-18 08:02:59+00'),
(6, 10, '2024.1', '2024-04-04 10:00:00+00');

INSERT INTO medio_pago (id, id_titular, tipo, fecha_registro, numero, nombre_titular, mes_vencimiento, anio_vencimiento) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 'MASTERCARD', '2024-05-20', 'AES-256-GCM:clave-2026-01:lADL2F50/cjO7WPMl8RUQ8TbDrrH1VqEnhQsLfNbYlCMgp+ZOjD82L4NhUU=', 'TECNORED SAS', 9, 2028),
(2, 2, 'VISA', '2025-01-14', 'AES-256-GCM:clave-2026-01:C12kvBCNciPDUDXVct7PcLUJvVMXMebbrechnz3uyJ6Hdd2lbZkDG6gxN2k=', 'REDANDINA LTDA', 3, 2027),
(3, 3, 'VISA', '2025-06-02', 'AES-256-GCM:clave-2026-01:So5QPPsAtzc2NcYHZHx44EIUxCHS7cXbRAgNE4CnIm/dfb3GUJgMtMSJZ0w=', 'HOSTING LLANOS SAS', 11, 2029),
(4, 4, 'DINERS', '2023-11-08', 'AES-256-GCM:clave-2026-01:qnkkike+URa309Vds/nSC0JB5F5M41e04Vi0hjNCg65YY7Rc1Gcv57bG', 'PACIFICO DIGITAL SAS', 6, 2027),
(5, 5, 'MASTERCARD', '2026-03-23', 'AES-256-GCM:clave-2026-01:+lcbrjdAGgZUt+Y1GQ2+BGQjovRF6uGV8tqkMdVJPxamVBe3XU0GkLC9fcs=', 'WEB NORTE SAS', 1, 2030),
(6, 6, 'VISA', '2025-09-15', 'AES-256-GCM:clave-2026-01:mPmGho+6TIG+L7O/zSE9CABCwEAkjqHXOzyrxgvhtWOf4TeWBZoZemmZOa8=', 'LAURA M GOMEZ', 12, 2028),
(7, 7, 'MASTERCARD', '2026-02-01', 'AES-256-GCM:clave-2026-01:XsFmxX9kzswvfG1mFmpUyQkB0PEQZNgcxmqUL0azptae0K4ObWaVy+86LjA=', 'VALERIA GOMEZ A', 7, 2029),
(8, 8, 'VISA', '2025-11-30', 'AES-256-GCM:clave-2026-01:/HnYUu7k4AVLugTSE3OXjdaVRP17Z0KRPg0LByeELqdEmLCRmXhmgwXX+7o=', 'PEDRO SAENZ', 4, 2027),
(9, 9, 'VISA', '2026-06-18', 'AES-256-GCM:clave-2026-01:4VCKY6enTr12bBJAMxj8xFhkxlmi9AVx/s7ec4kEtPTMcKbW/0vDhB5xM7U=', 'AMINA OKAFOR', 10, 2028),
(10, 6, 'DINERS', '2026-03-02', 'AES-256-GCM:clave-2026-01:kdYuaqBqi1dlm28UKzbiKzadY9iPiMVdW2UNTlM9112vEMx/1FBqK1sS', 'LAURA M GOMEZ', 5, 2030);

INSERT INTO sitio_web (id, id_titular, id_paquete, id_plan, nombre, plataforma, estado, fecha_contratacion, fecha_proximo_cobro) OVERRIDING SYSTEM VALUE VALUES
(1, 6, 2, 2, 'tiendalaura', 'UNIX', 'ACTIVO', '2025-10-01', '2027-01-01'),
(2, 6, 1, 1, 'blogsugamuxi', 'UNIX', 'ACTIVO', '2025-09-15', '2026-12-01'),
(3, 6, 1, 4, 'portafolio', 'WINDOWS', 'DADO_DE_BAJA', '2025-09-15', '2026-09-15'),
(4, 7, 3, 1, 'valeriagomezestudio', 'UNIX', 'ACTIVO', '2026-02-01', '2026-12-01'),
(5, 8, 2, 3, 'ferreteriasaenz', 'WINDOWS', 'ACTIVO', '2025-11-30', '2026-11-30'),
(6, 9, 1, 2, 'okafortextiles', 'UNIX', 'ACTIVO', '2026-06-18', '2026-12-18'),
(7, 10, 1, 1, 'paezfotografia', 'UNIX', 'SUSPENDIDO', '2024-04-04', '2026-05-04');

INSERT INTO dominio (id, id_sitio_web, nombre, estado, fecha_registro, fecha_vencimiento) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 'tiendalaura.com.co', 'ACTIVO', '2025-10-03', '2027-10-03'),
(2, 2, 'sugamuxi.co', 'ACTIVO', '2024-02-11', '2027-02-11'),
(3, 4, 'valeriagomez.com', 'ACTIVO', '2026-02-03', '2027-02-03'),
(4, 5, 'ferreteriasaenz.com.co', 'ACTIVO', '2025-12-02', '2026-12-02'),
(5, 6, 'okafortextiles.africa', 'ACTIVO', '2026-06-20', '2027-06-20'),
(6, 7, 'paezfotografia.co', 'VENCIDO', '2024-04-06', '2026-04-06');

INSERT INTO registrador (id, nombre, url_recepcion, referencia_credencial, activo) OVERRIDING SYSTEM VALUE VALUES
(1, 'Registro Andino S.A.S.', 'https://api.registroandino.co/v1/solicitudes', 'registradores/registro-andino', TRUE),
(2, 'DomiNet Global', 'https://partners.dominet.example/xml/requests', 'registradores/dominet-global', TRUE),
(3, 'Sur Dominios', 'https://api.surdominios.example/recepcion', 'registradores/sur-dominios', TRUE),
(4, 'AfroNames Registry', 'https://registry.afronames.example/inbound', 'registradores/afronames', FALSE);

INSERT INTO registrador_extension (id_registrador, extension) VALUES
(1, '.co'), (1, '.com.co'), (1, '.net.co'),
(2, '.com'), (2, '.net'), (2, '.org'),
(3, '.com'), (3, '.info'), (3, '.io'),
(4, '.africa'), (4, '.co.za');

INSERT INTO solicitud_dominio (id, numero, tipo, nombre_dominio, periodo_anios, codigo_autorizacion_transferencia, estado, fecha_solicitud, fecha_envio, acuse_recibo, fecha_respuesta, codigo_respuesta, mensaje_respuesta, id_solicitante, id_sitio_web, id_registrador, id_dominio_resultante) OVERRIDING SYSTEM VALUE VALUES
(1, 'SD-2025-000101', 'REGISTRO', 'tiendalaura.com.co', 2, NULL, 'APROBADA', '2025-10-02 13:10:00+00', '2025-10-02 13:10:05+00', 'RA-ACK-558120', '2025-10-03 09:41:17+00', '1000', 'Dominio registrado correctamente', 6, 1, 1, 1),
(2, 'SD-2026-000117', 'TRANSFERENCIA', 'sugamuxi.co', 1, 'TRF-8KQ2-77PA', 'APROBADA', '2026-01-25 15:00:00+00', '2026-01-25 15:00:04+00', 'RA-ACK-601944', '2026-01-30 10:12:55+00', '1000', 'Transferencia completada', 6, 2, 1, 2),
(3, 'SD-2026-000150', 'REGISTRO', 'lauradisenos.co', 1, NULL, 'ENVIADA', '2026-10-30 21:15:00+00', '2026-10-30 21:15:03+00', 'RA-ACK-702311', NULL, NULL, NULL, 6, 1, 1, NULL),
(4, 'SD-2026-000151', 'REGISTRO', 'okafortextiles.africa', 1, NULL, 'APROBADA', '2026-06-18 09:00:00+00', '2026-06-18 09:00:06+00', 'AF-77810', '2026-06-20 07:30:00+00', '200', 'Registered', 9, 6, 4, 5),
(5, 'SD-2026-000152', 'REGISTRO', 'ferreteriasaenz.com', 1, NULL, 'RECHAZADA', '2026-10-28 14:20:00+00', '2026-10-28 14:20:02+00', 'DN-ACK-11902', '2026-10-28 18:02:41+00', '2302', 'Object exists: el dominio ya está registrado por otro titular', 8, 5, 2, NULL);

INSERT INTO contacto_dominio (id, id_solicitud, tipo, nombre, organizacion, correo, telefono, direccion_linea, direccion_ciudad, direccion_region, direccion_codigo_postal, direccion_codigo_pais) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 'TITULAR', 'Laura Marcela Gómez Ruiz', NULL, 'laura.gomez@correo.co', '+573001234567', 'Calle 11 # 10-24, barrio Centro', 'Sogamoso', 'Boyacá', '152210', 'CO'),
(2, 1, 'ADMINISTRATIVO', 'Laura Marcela Gómez Ruiz', NULL, 'laura.gomez@correo.co', '+573001234567', 'Calle 11 # 10-24, barrio Centro', 'Sogamoso', 'Boyacá', '152210', 'CO'),
(3, 1, 'TECNICO', 'Soporte ChibchaWEB', 'ChibchaWEB', 'soporte@chibchaweb.co', '+576087700000', 'Carrera 11 # 14-30', 'Sogamoso', 'Boyacá', '152210', 'CO'),
(4, 1, 'FACTURACION', 'Laura Marcela Gómez Ruiz', NULL, 'laura.gomez@correo.co', '+573001234567', 'Calle 11 # 10-24, barrio Centro', 'Sogamoso', 'Boyacá', '152210', 'CO'),
(5, 2, 'TITULAR', 'Laura Marcela Gómez Ruiz', NULL, 'laura.gomez@correo.co', '+573001234567', 'Calle 11 # 10-24, barrio Centro', 'Sogamoso', 'Boyacá', '152210', 'CO'),
(6, 2, 'TECNICO', 'Soporte ChibchaWEB', 'ChibchaWEB', 'soporte@chibchaweb.co', '+576087700000', 'Carrera 11 # 14-30', 'Sogamoso', 'Boyacá', '152210', 'CO'),
(7, 3, 'TITULAR', 'Laura Marcela Gómez Ruiz', NULL, 'laura.gomez@correo.co', '+573001234567', 'Calle 11 # 10-24, barrio Centro', 'Sogamoso', 'Boyacá', '152210', 'CO'),
(8, 4, 'TITULAR', 'Amina Okafor', 'Okafor Textiles Ltd.', 'amina.okafor@correo.ng', '+2348031234567', '14 Adeola Odeku Street, Victoria Island', 'Lagos', 'Lagos', '101241', 'NG'),
(9, 5, 'TITULAR', 'Pedro Sáenz Mora', 'Ferretería Sáenz', 'pedro.saenz@correo.co', '+573014445566', 'Transversal 5 # 12-08', 'Duitama', 'Boyacá', NULL, 'CO');

INSERT INTO orden_cobro (id, numero, fecha_generacion, fecha_limite_pago, estado, id_pagador) OVERRIDING SYSTEM VALUE VALUES
(1, 'OC-2026-000377', '2026-09-01', '2026-09-10', 'PAGADA', 6),
(2, 'OC-2026-000418', '2026-10-01', '2026-10-10', 'PAGADA', 6),
(3, 'OC-2026-000512', '2026-11-01', '2026-11-10', 'PENDIENTE', 6),
(4, 'OC-2026-000513', '2026-11-01', '2026-11-10', 'PENDIENTE', 1),
(5, 'OC-2026-000514', '2026-11-01', '2026-11-10', 'PENDIENTE', 7),
(6, 'OC-2026-000341', '2026-08-01', '2026-08-10', 'PAGADA', 6);

INSERT INTO linea_cobro (id, id_orden, concepto, periodo_inicio, periodo_fin, valor, valor_moneda, id_sitio_web) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 'Chibcha-Plata mensual - blogsugamuxi', '2026-09-01', '2026-09-30', 29900, 'COP', 2),
(2, 2, 'Chibcha-Oro trimestral - tiendalaura', '2026-10-01', '2026-12-31', 139900, 'COP', 1),
(3, 3, 'Chibcha-Oro trimestral - tiendalaura', '2027-01-01', '2027-03-31', 139900, 'COP', 1),
(4, 3, 'Chibcha-Plata mensual - blogsugamuxi', '2026-11-01', '2026-11-30', 29900, 'COP', 2),
(5, 4, 'Chibcha-Oro semestral - ferreteriasaenz (cartera TecnoRed)', '2026-11-30', '2027-05-29', 269900, 'COP', 5),
(6, 5, 'Chibcha-Platino mensual - valeriagomezestudio', '2026-11-01', '2026-11-30', 79900, 'COP', 4),
(7, 6, 'Chibcha-Plata mensual - blogsugamuxi', '2026-08-01', '2026-08-31', 29900, 'COP', 2);

INSERT INTO pago (id, id_orden, fecha_hora, monto, monto_moneda, referencia_transaccion, descripcion_medio_pago, estado, codigo_autorizacion, codigo_respuesta, numero_comprobante) OVERRIDING SYSTEM VALUE VALUES
(1, 6, '2026-08-01 00:35:12+00', 29900, 'COP', 'PG-5A9E44', 'VISA **** 1111', 'RECHAZADO', NULL, '51', NULL),
(2, 6, '2026-08-02 10:12:40+00', 29900, 'COP', 'PG-5B0D17', 'VISA **** 1111', 'APROBADO', 'A84219', '00', 'CP-2026-00341'),
(3, 1, '2026-09-01 00:38:05+00', 29900, 'COP', 'PG-6C1B09', 'VISA **** 1111', 'APROBADO', 'A90377', '00', 'CP-2026-00377'),
(4, 2, '2026-10-01 00:41:19+00', 139900, 'COP', 'PG-7F3A21', 'VISA **** 1111', 'APROBADO', 'B11846', '00', 'CP-2026-00418'),
(5, 3, '2026-11-01 00:44:53+00', 169800, 'COP', 'PG-8D2C55', 'VISA **** 1111', 'EN_VERIFICACION', NULL, '09', NULL);

INSERT INTO liquidacion_comision (id, numero, periodo_inicio, periodo_fin, numero_dominios, base_comision, base_comision_moneda, categoria_aplicada, tasa_aplicada, valor_comision, valor_comision_moneda, estado, fecha_generacion, fecha_aprobacion, id_distribuidor, id_aprobador) OVERRIDING SYSTEM VALUE VALUES
(1, 'LQ-2026-0041', '2026-09-01', '2026-09-30', 134, 9480000, 'COP', 'PREMIUM', 0.15, 1422000, 'COP', 'GIRADA', '2026-10-01', '2026-10-05', 1, 2),
(2, 'LQ-2026-0042', '2026-09-01', '2026-09-30', 87, 5236000, 'COP', 'BASICO', 0.10, 523600, 'COP', 'APROBADA', '2026-10-01', '2026-10-06', 2, 2),
(3, 'LQ-2026-0043', '2026-09-01', '2026-09-30', 42, 2118000, 'COP', 'BASICO', 0.10, 211800, 'COP', 'CALCULADA', '2026-10-01', NULL, 3, NULL),
(4, 'LQ-2026-0044', '2026-09-01', '2026-09-30', 112, 7904000, 'COP', 'PREMIUM', 0.15, 1185600, 'COP', 'CALCULADA', '2026-10-01', NULL, 4, NULL),
(5, 'LQ-2026-0045', '2026-09-01', '2026-09-30', 9, 389000, 'COP', 'BASICO', 0.10, 38900, 'COP', 'CALCULADA', '2026-10-01', NULL, 5, NULL),
(6, 'LQ-2026-0046', '2026-10-01', '2026-10-31', 136, 9712000, 'COP', NULL, NULL, NULL, NULL, 'CONTABILIZADA', '2026-11-01', NULL, 1, NULL);

INSERT INTO cheque (id, id_liquidacion, consecutivo, beneficiario, valor, valor_moneda, fecha_giro, estado, fecha_estado) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 'CH-001208', 'TecnoRed S.A.S.', 1422000, 'COP', '2026-10-06', 'ENVIADO', '2026-10-08');

INSERT INTO ticket (id, consecutivo, descripcion, prioridad, estado, fecha_apertura, fecha_cierre, solucion, id_reportado_por, id_sitio_afectado, id_categoria, id_nivel_actual, id_agente_asignado) OVERRIDING SYSTEM VALUE VALUES
(1, 'TK-2026-000198', 'El certificado SSL del blog aparece vencido y el navegador muestra advertencia de sitio no seguro.', 'MEDIA', 'CERRADO', '2026-10-12 15:02:00+00', '2026-10-12 17:40:00+00', 'Se renovó el certificado y se reinició el servicio web. Se verificó el acceso por HTTPS.', 6, 2, 3, 2, 4),
(2, 'TK-2026-000231', 'Desde ayer en la tarde las cuentas ventas@tiendalaura.com.co y pedidos@tiendalaura.com.co no reciben correos. Al enviar desde Gmail llega un rebote con el error 550.', 'MEDIA', 'ASIGNADO', '2026-10-31 13:25:00+00', NULL, NULL, 6, 1, 1, 2, 4),
(3, 'TK-2026-000240', 'La tienda de nuestro cliente ferreteriasaenz no carga y devuelve error 500 en todas las páginas.', 'CRITICA', 'ABIERTO', '2026-11-01 02:10:00+00', NULL, NULL, 1, 5, 5, NULL, NULL);

INSERT INTO seguimiento_ticket (id, id_ticket, fecha_hora, tipo, descripcion, registrado_por) OVERRIDING SYSTEM VALUE VALUES
(1, 1, '2026-10-12 15:20:00+00', 'ACCION', 'Se confirma que el certificado venció el 11 de octubre.', 'carlos.rincon@chibchaweb.co'),
(2, 1, '2026-10-12 17:40:00+00', 'CIERRE', 'Certificado renovado; el cliente confirma acceso normal.', 'carlos.rincon@chibchaweb.co'),
(3, 2, '2026-10-31 13:40:00+00', 'ACCION', 'Se revisan los registros MX y la cuota de las cuentas; están correctos.', 'diana.torres@chibchaweb.co'),
(4, 2, '2026-10-31 14:05:00+00', 'ESCALAMIENTO', 'El rebote 550 viene del filtro antispam del servidor; requiere revisar la configuración SPF y DKIM del dominio.', 'diana.torres@chibchaweb.co'),
(5, 2, '2026-10-31 14:30:00+00', 'COMUNICACION', 'Se informa a la cliente que el caso pasó a nivel intermedio y se atenderá hoy.', 'carlos.rincon@chibchaweb.co');

INSERT INTO lote_migracion (id, nombre_archivo_origen, fecha_carga, estado, total_leidos, total_consolidados, ultimo_registro_procesado, fecha_consolidacion) OVERRIDING SYSTEM VALUE VALUES
(1, 'exportacion_legado_2026-10.csv', '2026-10-20 22:00:00+00', 'VALIDADO', 5, 0, 5, NULL);

INSERT INTO regla_validacion (id, tipo, codigo, descripcion, clasificacion_si_falla) OVERRIDING SYSTEM VALUE VALUES
(1, 'INTEGRIDAD_REFERENCIAL', 'R-INT-01', 'Cada sitio, dominio y medio de pago del lote pertenece a un cliente del mismo lote o ya registrado.', 'NO_CONFIABLE'),
(2, 'VIGENCIA_PAQUETE', 'R-VIG-01', 'El paquete del contrato de hosting existe y está activo en el catálogo.', 'DUDOSO'),
(3, 'CONSISTENCIA_PLAN', 'R-PLA-01', 'La periodicidad del contrato corresponde a un plan válido (1, 3, 6 o 12 meses).', 'DUDOSO'),
(4, 'VALIDEZ_MEDIO_PAGO', 'R-MED-01', 'La tarjeta del registro supera la validación de su franquicia.', 'NO_CONFIABLE');

INSERT INTO registro_legado (id, id_lote, numero_linea, tipo, clave_legada, contenido, clasificacion, consolidado) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 1, 'CLIENTE', 'CLI-00412', 'tipoDocumento=CC;numeroDocumento=1032456789;nombres=Martha Lucía;apellidos=Cely Rojas;correo=martha.cely@correo.co;pais=CO', 'CONFIABLE', FALSE),
(2, 1, 2, 'SITIO_WEB', 'SIT-00977', 'clienteLegado=CLI-00412;nombre=celyartesanias;plataforma=UNIX', 'CONFIABLE', FALSE),
(3, 1, 3, 'CONTRATO_HOSTING', 'CON-01530', 'sitioLegado=SIT-00977;paquete=Chibcha-Bronce;mesesPeriodo=2', 'DUDOSO', FALSE),
(4, 1, 4, 'DOMINIO', 'DOM-02210', 'sitioLegado=SIT-01003;nombre=celyartesanias.co', 'NO_CONFIABLE', FALSE),
(5, 1, 5, 'MEDIO_PAGO', 'MED-00388', 'clienteLegado=CLI-00412;franquicia=VISA;numero=AES-256-GCM:clave-2026-01:Lx7cV0bN3mQ6wE9rT2yU5iO8pA1sD4fG7hJ0kL3zX6c=;mes=8;anio=2027', 'CONFIABLE', FALSE);

INSERT INTO inconsistencia (id, id_registro, id_regla, detalle) OVERRIDING SYSTEM VALUE VALUES
(1, 3, 2, 'El paquete Chibcha-Bronce no existe en el catálogo actual.'),
(2, 3, 3, 'La periodicidad de 2 meses no corresponde a ningún plan.'),
(3, 4, 1, 'El dominio celyartesanias.co apunta al sitio SIT-01003, que no está en el lote.');

INSERT INTO rol (id, nombre, descripcion, id_rol_padre) OVERRIDING SYSTEM VALUE VALUES
(1, 'CONTRATANTE', 'Permisos comunes de clientes y distribuidores; no se asigna directamente a una cuenta.', NULL),
(2, 'CLIENTE', 'Portal de autoservicio: perfil propio y sitios web.', 1),
(3, 'DISTRIBUIDOR', 'Portal de autoservicio: cartera de clientes y comisiones.', 1),
(4, 'EMPLEADO', 'Gestión de perfiles, consultas y solicitudes de dominio.', NULL),
(5, 'AGENTE_SOPORTE', 'Atención, escalamiento y cierre de tickets.', 4),
(6, 'RESPONSABLE_FINANCIERO', 'Cobros, liquidaciones de comisión y cheques.', 4),
(7, 'ADMINISTRADOR', 'Seguridad, empleados, catálogo, registradores y migración.', 4);

INSERT INTO permiso (id, codigo, descripcion, modulo) OVERRIDING SYSTEM VALUE VALUES
(1, 'MOD01.GESTIONAR_PERFIL_PROPIO', 'Ver y modificar el perfil propio y sus medios de pago', 'MOD-01'),
(2, 'MOD01.GESTIONAR_CLIENTES', 'Crear, modificar y dar de baja perfiles de cliente', 'MOD-01'),
(3, 'MOD01.GESTIONAR_SITIOS', 'Registrar, modificar y dar de baja sitios web', 'MOD-01'),
(4, 'MOD01.GESTIONAR_CATALOGO', 'Administrar paquetes, planes y tarifas', 'MOD-01'),
(5, 'MOD02.GESTIONAR_EMPLEADOS', 'Crear y modificar perfiles de empleado', 'MOD-02'),
(6, 'MOD02.GESTIONAR_DISTRIBUIDORES', 'Crear y modificar perfiles de distribuidor', 'MOD-02'),
(7, 'MOD02.ASOCIAR_CLIENTES', 'Asociar clientes a la cartera de un distribuidor', 'MOD-02'),
(8, 'MOD03.CONSULTAR_CLIENTES', 'Consultar clientes en vista básica y detallada', 'MOD-03'),
(9, 'MOD03.CONSULTAR_EMPLEADOS', 'Consultar empleados en vista básica y detallada', 'MOD-03'),
(10, 'MOD03.CONSULTAR_DISTRIBUIDORES', 'Consultar distribuidores en vista básica y detallada', 'MOD-03'),
(11, 'MOD03.CONSULTAR_CARTERA', 'Consultar los clientes de la cartera propia', 'MOD-03'),
(12, 'MOD04.COBRAR', 'Ejecutar el ciclo de cobro y cargar órdenes a la tarjeta', 'MOD-04'),
(13, 'MOD04.CONSULTAR_PAGOS', 'Consultar el histórico de pagos', 'MOD-04'),
(14, 'MOD05.SOLICITAR_DOMINIO', 'Registrar solicitudes de registro o transferencia de dominio', 'MOD-05'),
(15, 'MOD05.ENVIAR_SOLICITUD', 'Generar y enviar el XML de la solicitud al registrador', 'MOD-05'),
(16, 'MOD05.GESTIONAR_REGISTRADORES', 'Administrar el catálogo de registradores', 'MOD-05'),
(17, 'MOD06.CALCULAR_COMISIONES', 'Contabilizar la base y calcular comisiones', 'MOD-06'),
(18, 'MOD06.APROBAR_LIQUIDACION', 'Aprobar liquidaciones de comisión', 'MOD-06'),
(19, 'MOD06.GIRAR_CHEQUE', 'Generar cheques y registrar su estado', 'MOD-06'),
(20, 'MOD06.CONSULTAR_COMISIONES', 'Consultar las comisiones propias', 'MOD-06'),
(21, 'MOD07.RADICAR_TICKET', 'Registrar tickets de soporte', 'MOD-07'),
(22, 'MOD07.CONSULTAR_TICKETS', 'Consultar tickets', 'MOD-07'),
(23, 'MOD07.ATENDER', 'Atender tickets asignados', 'MOD-07'),
(24, 'MOD07.ESCALAR', 'Escalar tickets al siguiente nivel', 'MOD-07'),
(25, 'MOD07.CERRAR', 'Registrar la solución y cerrar tickets', 'MOD-07'),
(26, 'MOD07.ASIGNAR_NIVEL', 'Asignar el nivel de soporte de un agente', 'MOD-07'),
(27, 'MOD08.CARGAR', 'Cargar datos del sistema legado', 'MOD-08'),
(28, 'MOD08.VALIDAR', 'Validar la confiabilidad de un lote', 'MOD-08'),
(29, 'MOD08.CONSOLIDAR', 'Consolidar los registros confiables', 'MOD-08'),
(30, 'MOD09.GESTIONAR_ROLES', 'Administrar roles, permisos y cuentas', 'MOD-09'),
(31, 'MOD09.CONSULTAR_AUDITORIA', 'Consultar la bitácora de auditoría', 'MOD-09');

INSERT INTO rol_permiso (id_rol, id_permiso) VALUES
(1, 13), (1, 14), (1, 21), (1, 22),
(2, 1), (2, 3),
(3, 11), (3, 20),
(4, 2), (4, 3), (4, 6), (4, 7), (4, 8), (4, 9), (4, 10), (4, 14), (4, 15), (4, 22),
(5, 23), (5, 24), (5, 25),
(6, 12), (6, 13), (6, 17), (6, 18), (6, 19),
(7, 4), (7, 5), (7, 16), (7, 26), (7, 27), (7, 28), (7, 29), (7, 30), (7, 31);

INSERT INTO cuenta_usuario (id, nombre_usuario, hash_contrasenia, sal, estado, intentos_fallidos, fecha_ultimo_acceso, fecha_bloqueo, id_titular_contratante, id_titular_empleado) OVERRIDING SYSTEM VALUE VALUES
(1, 'laura.gomez@correo.co', 'JAkEfX0VIMneQy4Q8UlYRPC8xGNC+wgch9TpAYLI9y4=', 'nDH49rEXNrpBaRKXlNHMzA==', 'ACTIVA', 0, '2026-10-31 13:20:00+00', NULL, 6, NULL),
(2, 'valeria.gomez@correo.co', '84AzihLwFkOUrLDd6pE4t7z4hwLfo5dqrStB3CHZm/k=', 'URPel3+fvGrvH/POkaAb6Q==', 'ACTIVA', 0, '2026-10-29 19:02:00+00', NULL, 7, NULL),
(3, 'pedro.saenz@correo.co', '7vcySS7sGr/vJJFdybc7WbT7h8KpRBVUiHjeqXilolo=', 'L1/DPtxx664uwJLltM5cVA==', 'BLOQUEADA', 5, '2026-10-15 08:10:00+00', '2026-10-15 08:10:00+00', 8, NULL),
(4, 'contacto@tecnored.co', 'ayBzMksMh6IH9Np1YMBLArD21vWrr4eQBLhZXXJzmho=', 'i1/82uA0PvZzfhWlNYtThg==', 'ACTIVA', 0, '2026-11-01 02:05:00+00', NULL, 1, NULL),
(5, 'gerencia@redandina.com.co', '71Gyelr44L4ZiK0TEmOSqYLVVXd5/mJG87Kp64KOytI=', 'HeQlQJhb+zqFGb8Ys1dwig==', 'ACTIVA', 1, '2026-10-20 16:44:00+00', NULL, 2, NULL),
(6, 'andres.pinto@chibchaweb.co', '+kK6HVoj8KlJ0CraBMUUBxDn4oBDc+mfJ1J6Grbn7uY=', 'ZrsKcuLC8Zhio/MRbh2QOw==', 'ACTIVA', 0, '2026-11-01 13:00:00+00', NULL, NULL, 1),
(7, 'maria.lopez@chibchaweb.co', 'rRCj2Xg/QEhCwQILZIiAWUOgshxE6oNAJweVHO3ocIk=', 'vBFW6xRJCg8H2Ksvj+IroA==', 'ACTIVA', 0, '2026-11-01 12:30:00+00', NULL, NULL, 2),
(8, 'sofia.vargas@chibchaweb.co', 'KfBRC74sRZw9FFTSIuuzgPmUQSQSl45Zxw36hXuvEiM=', 'gHdIARFEC1tJgEuBv/GFbQ==', 'ACTIVA', 0, '2026-11-01 11:15:00+00', NULL, NULL, 3),
(9, 'carlos.rincon@chibchaweb.co', 'CO5ygdmXJOTcioi1vH4mQRi+8dZZGtPRMSV9TXL4aSM=', 'FJEHfOI9mf+7HwxIMgje5g==', 'ACTIVA', 0, '2026-11-01 13:45:00+00', NULL, NULL, 4),
(10, 'diana.torres@chibchaweb.co', 'xUs6UuEDsR2Og6f/hLLYJ9ZnVq+0Mx+Vz84dQo562MI=', 'WLtYNelVfS4Asp8oT11cvQ==', 'ACTIVA', 0, '2026-10-31 22:00:00+00', NULL, NULL, 5),
(11, 'julian.mesa@chibchaweb.co', 'UGxBOhqOAi9cCP/EBap0sWKRf8i45N7f33QdIY+31VE=', 'Vm7TavSP6+BpY7wtCb3FLg==', 'ACTIVA', 0, '2026-10-30 09:30:00+00', NULL, NULL, 6);

INSERT INTO cuenta_rol (id_cuenta, id_rol) VALUES
(1, 2), (2, 2), (3, 2), (4, 3), (5, 3),
(6, 4), (7, 6), (8, 7), (9, 5), (10, 5), (11, 5);

INSERT INTO sesion (id, id_cuenta, identificador, inicio, vencimiento, cierre) OVERRIDING SYSTEM VALUE VALUES
(1, 1, 'f3a9c1e7b2d84a6f9e0c5b7d1a2e4f6c8b0d2e4f6a8c0e2a', '2026-10-31 13:20:00+00', '2026-10-31 13:50:00+00', '2026-10-31 13:31:12+00'),
(2, 9, '7b1d3f5a9c2e4b6d8f0a1c3e5b7d9f1a3c5e7b9d1f3a5c7e', '2026-11-01 13:45:00+00', '2026-11-01 14:15:00+00', NULL),
(3, 7, '2c4e6a8b0d2f4a6c8e0b2d4f6a8c0e2b4d6f8a0c2e4b6d8f', '2026-11-01 12:30:00+00', '2026-11-01 13:00:00+00', NULL);

INSERT INTO token_recuperacion (id, id_cuenta, valor_hash, fecha_expiracion, usado) OVERRIDING SYSTEM VALUE VALUES
(1, 3, 'b8e2f0c4a6d1e3f5a7c9b1d3e5f7a9c1e3b5d7f9a1c3e5b7d9f1a3c5e7b9d1f3', '2026-10-15 08:40:00+00', FALSE),
(2, 1, 'a1c3e5b7d9f1a3c5e7b9d1f3a5c7e9b1d3f5a7c9e1b3d5f7a9c1e3b5d7f9a1c3', '2026-03-10 18:30:00+00', TRUE);

INSERT INTO registro_auditoria (id, fecha_hora_utc, nombre_usuario, rol, operacion, resultado, detalle) OVERRIDING SYSTEM VALUE VALUES
(1, '2026-10-05 15:12:03+00', 'maria.lopez@chibchaweb.co', 'RESPONSABLE_FINANCIERO', 'MOD06.APROBAR_LIQUIDACION', 'EXITOSA', 'Liquidación LQ-2026-0041 aprobada'),
(2, '2026-10-06 09:00:41+00', 'maria.lopez@chibchaweb.co', 'RESPONSABLE_FINANCIERO', 'MOD06.GIRAR_CHEQUE', 'EXITOSA', 'Cheque CH-001208 girado a TecnoRed S.A.S.'),
(3, '2026-10-15 08:10:00+00', 'pedro.saenz@correo.co', 'CLIENTE', 'MOD09.AUTENTICAR', 'FALLIDA', 'Quinto intento fallido; cuenta bloqueada y enlace de desbloqueo enviado'),
(4, '2026-11-01 00:44:53+00', 'SISTEMA', 'SISTEMA', 'MOD04.COBRO', 'EXITOSA', 'Orden OC-2026-000512 enviada a la pasarela; respuesta en verificación'),
(5, '2026-11-01 01:58:20+00', 'SISTEMA', 'SISTEMA', 'MOD09.CONTINGENCIA', 'PENDIENTE_SINCRONIZACION', 'Base de datos sin respuesta por 5 s; 2 operaciones guardadas en el archivo de contingencia'),
(6, '2026-11-01 02:03:47+00', 'SISTEMA', 'SISTEMA', 'MOD09.SINCRONIZACION', 'EXITOSA', '2 operaciones reintegradas en orden cronológico');

INSERT INTO contratante (id, tipo_documento, numero_documento, correo, telefono, direccion_linea, direccion_ciudad, direccion_region, direccion_codigo_postal, direccion_codigo_pais, estado, fecha_registro) OVERRIDING SYSTEM VALUE VALUES
(11, 'CC', '1010111211', 'camilo.herrera@correo.co', '+573101110011', 'Calle 85 # 15-20, oficina 301', 'Bogotá D.C.', 'Bogotá D.C.', '110221', 'CO', 'ACTIVO', '2026-02-10'),
(12, 'CC', '1020222322', 'luisa.ortiz@correo.co', '+573102220022', 'Carrera 43A # 1-50, local 12', 'Medellín', 'Antioquia', '050021', 'CO', 'ACTIVO', '2026-02-24'),
(13, 'CC', '1030333433', 'marcos.bernal@correo.co', '+573103330033', 'Carrera 27 # 36-14', 'Bucaramanga', 'Santander', '680003', 'CO', 'ACTIVO', '2026-03-12'),
(14, 'CC', '40111222', 'diana.rojas@correo.co', '+573104440044', 'Carrera 10 # 19-65, local 4', 'Tunja', 'Boyacá', '150001', 'CO', 'ACTIVO', '2026-04-06'),
(15, 'CC', '74333444', 'sergio.moreno@correo.co', '+573105550055', 'Calle 24 # 19-30', 'Paipa', 'Boyacá', '150210', 'CO', 'ACTIVO', '2026-04-21');

INSERT INTO cliente (id, nombres, apellidos, id_distribuidor) VALUES
(11, 'Camilo Andrés', 'Herrera Duarte', 1),
(12, 'Luisa Fernanda', 'Ortiz Parra', 1),
(13, 'Marcos Julián', 'Bernal Silva', 1),
(14, 'Diana Patricia', 'Rojas Cely', 2),
(15, 'Sergio Iván', 'Moreno Pinzón', 2);

INSERT INTO autorizacion_tratamiento_datos (id, id_titular, version_politica, fecha_aceptacion) OVERRIDING SYSTEM VALUE VALUES
(7, 11, '2026.1', '2026-02-10 15:00:00+00'),
(8, 12, '2026.1', '2026-02-24 16:10:00+00'),
(9, 13, '2026.1', '2026-03-12 14:30:00+00'),
(10, 14, '2026.1', '2026-04-06 13:45:00+00'),
(11, 15, '2026.1', '2026-04-21 17:20:00+00');

INSERT INTO sitio_web (id, id_titular, id_paquete, id_plan, nombre, plataforma, estado, fecha_contratacion, fecha_proximo_cobro) OVERRIDING SYSTEM VALUE VALUES
(8, 11, 2, 2, 'mayoristadelnorte', 'UNIX', 'ACTIVO', '2026-02-12', '2027-02-15'),
(9, 12, 3, 1, 'agenciaboreal', 'UNIX', 'ACTIVO', '2026-02-26', '2026-12-01'),
(10, 13, 3, 1, 'colegiosagradocorazon', 'UNIX', 'ACTIVO', '2026-03-14', '2026-12-01'),
(11, 14, 1, 1, 'distribuidoraandina', 'UNIX', 'ACTIVO', '2026-04-08', '2026-12-01'),
(12, 15, 2, 3, 'cafeboyaca', 'UNIX', 'ACTIVO', '2026-04-23', '2027-05-22');

INSERT INTO dominio (id, id_sitio_web, nombre, estado, fecha_registro, fecha_vencimiento) OVERRIDING SYSTEM VALUE
SELECT n + 6,
       CASE WHEN n <= 40 THEN 8 WHEN n <= 80 THEN 9 ELSE 10 END,
       'cartera' || lpad(n::text, 3, '0') || '.com.co',
       'ACTIVO',
       DATE '2026-02-15' + n,
       (DATE '2026-02-15' + n + INTERVAL '2 years')::date
FROM generate_series(1, 110) AS n;

INSERT INTO dominio (id, id_sitio_web, nombre, estado, fecha_registro, fecha_vencimiento) OVERRIDING SYSTEM VALUE
SELECT n + 116,
       CASE WHEN n <= 6 THEN 11 ELSE 12 END,
       'andina' || lpad(n::text, 2, '0') || '.co',
       CASE WHEN n = 12 THEN 'VENCIDO' ELSE 'ACTIVO' END,
       CASE WHEN n = 12 THEN DATE '2025-10-01' ELSE DATE '2026-04-10' + n END,
       CASE WHEN n = 12 THEN DATE '2026-10-01' ELSE (DATE '2026-04-10' + n + INTERVAL '1 year')::date END
FROM generate_series(1, 12) AS n;

INSERT INTO orden_cobro (id, numero, fecha_generacion, fecha_limite_pago, estado, id_pagador) OVERRIDING SYSTEM VALUE VALUES
(7, 'OC-2026-000601', '2026-11-01', '2026-11-10', 'PAGADA', 1),
(8, 'OC-2026-000602', '2026-11-15', '2026-11-25', 'PAGADA', 1),
(9, 'OC-2026-000603', '2026-11-01', '2026-11-10', 'PAGADA', 2),
(10, 'OC-2026-000604', '2026-11-20', '2026-11-30', 'PAGADA', 2);

INSERT INTO linea_cobro (id, id_orden, concepto, periodo_inicio, periodo_fin, valor, valor_moneda, id_sitio_web) OVERRIDING SYSTEM VALUE VALUES
(8, 7, 'Chibcha-Platino mensual - agenciaboreal (cartera TecnoRed)', '2026-11-01', '2026-11-30', 79900, 'COP', 9),
(9, 7, 'Chibcha-Platino mensual - colegiosagradocorazon (cartera TecnoRed)', '2026-11-01', '2026-11-30', 79900, 'COP', 10),
(10, 8, 'Chibcha-Oro trimestral - mayoristadelnorte (cartera TecnoRed)', '2026-11-15', '2027-02-14', 139900, 'COP', 8),
(11, 9, 'Chibcha-Plata mensual - distribuidoraandina (cartera RedAndina)', '2026-11-01', '2026-11-30', 29900, 'COP', 11),
(12, 10, 'Chibcha-Oro semestral - cafeboyaca (cartera RedAndina)', '2026-11-20', '2027-05-19', 269900, 'COP', 12);

INSERT INTO pago (id, id_orden, fecha_hora, monto, monto_moneda, referencia_transaccion, descripcion_medio_pago, estado, codigo_autorizacion, codigo_respuesta, numero_comprobante) OVERRIDING SYSTEM VALUE VALUES
(6, 7, '2026-11-02 00:36:40+00', 159800, 'COP', 'PG-9A1001', 'MASTERCARD ****', 'RECHAZADO', NULL, '51', NULL),
(7, 7, '2026-11-03 14:10:22+00', 159800, 'COP', 'PG-9A1002', 'MASTERCARD ****', 'APROBADO', 'C20511', '00', 'CP-2026-00601'),
(8, 8, '2026-11-18 10:25:47+00', 139900, 'COP', 'PG-9A1003', 'MASTERCARD ****', 'APROBADO', 'C21407', '00', 'CP-2026-00602'),
(9, 9, '2026-11-05 09:02:11+00', 29900, 'COP', 'PG-9A1004', 'VISA ****', 'APROBADO', 'C20644', '00', 'CP-2026-00603'),
(10, 10, '2026-11-22 16:48:30+00', 269900, 'COP', 'PG-9A1005', 'VISA ****', 'APROBADO', 'C21766', '00', 'CP-2026-00604');

INSERT INTO liquidacion_comision (id, numero, periodo_inicio, periodo_fin, numero_dominios, base_comision, base_comision_moneda, categoria_aplicada, tasa_aplicada, valor_comision, valor_comision_moneda, estado, fecha_generacion, fecha_aprobacion, id_distribuidor, id_aprobador) OVERRIDING SYSTEM VALUE VALUES
(7, 'LQ-2026-0040', '2026-08-01', '2026-08-31', 9, 3100000, 'COP', 'BASICO', 0.10, 310000, 'COP', 'ANULADA', '2026-09-01', NULL, 2, NULL);

DO $$
DECLARE
    t record;
BEGIN
    FOR t IN SELECT table_name FROM information_schema.columns
             WHERE table_schema = 'chibchaweb' AND column_name = 'id' AND is_identity = 'YES'
    LOOP
        EXECUTE format('SELECT setval(pg_get_serial_sequence(%L, %L), COALESCE((SELECT max(id) FROM chibchaweb.%I), 0) + 1, false)',
                       'chibchaweb.' || t.table_name, 'id', t.table_name);
    END LOOP;
END $$;
