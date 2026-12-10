-- ============================================================================
-- ClubBeat v2 — Datos iniciales
-- Configuración 3/60/90 y escenario demo.
-- Usuario demo: demo@clubbeat.local / ClubBeat2026 (BCrypt coste 12)
-- ============================================================================

insert into configuracion_propuesta (id_configuracion)
values (1);

insert into discoteca (nombre, descripcion, direccion)
values ('ClubBeat Demo', 'Discoteca de demostración', 'Dirección demo');

insert into sala (id_discoteca, nombre, descripcion)
select id_discoteca, 'Sala Principal', 'Sala de demostración'
from discoteca
where nombre = 'ClubBeat Demo';

insert into usuario (nombre, correo, hash_contrasena, es_administrador_general, activo)
values (
    'Administrador Demo',
    'demo@clubbeat.local',
    '$2a$12$Fj7xCUp.jgza/4w7ksHvA.uLyuXBK8IFv4HdTbRZjLuYrOlIS8sEK',
    true,
    true
);

insert into membresia (id_usuario, id_discoteca, rol)
select u.id_usuario, d.id_discoteca, 'ADMIN_DISCOTECA'
from usuario u
cross join discoteca d
where u.correo = 'demo@clubbeat.local'
  and d.nombre = 'ClubBeat Demo';
