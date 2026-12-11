# Prueba real de la Fase 4: sesiones, codigo de acceso y participacion.
# Adaptacion de scripts/prueba-fase1.ps1 (legado) a la API Spring Boot.
# Requiere la API escuchando (por defecto http://localhost:8080).
param(
    [string]$Base = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"
$tmp = Join-Path $env:TEMP "clubbeat-v2-resp.json"
$script:fallos = 0

function Api {
    param([string]$Metodo, [string]$Ruta, [string]$Cuerpo, [string]$Token)

    $cargs = @('-s', '-o', $tmp, '-w', '%{http_code}', '-X', $Metodo, "$Base$Ruta")
    if ($Cuerpo) {
        # PowerShell 5.1 destroza las comillas al pasar JSON a un ejecutable nativo.
        $archivoCuerpo = Join-Path $env:TEMP "clubbeat-v2-body.json"
        [IO.File]::WriteAllText($archivoCuerpo, $Cuerpo, [Text.UTF8Encoding]::new($false))
        $cargs += @('-H', 'Content-Type: application/json', '--data-binary', "@$archivoCuerpo")
    }
    if ($Token) { $cargs += @('-H', "Authorization: Bearer $Token") }

    $codigo = [int](& curl.exe @cargs)
    $texto = if (Test-Path $tmp) { Get-Content $tmp -Raw } else { '' }
    $json = $null
    if ($texto) { try { $json = $texto | ConvertFrom-Json } catch { } }

    return [pscustomobject]@{ Codigo = $codigo; Texto = $texto; Json = $json }
}

function Verificar {
    param([string]$Descripcion, $Valor, $Esperado)

    if ("$Valor" -eq "$Esperado") {
        Write-Host ("  OK   {0} -> {1}" -f $Descripcion, $Valor) -ForegroundColor DarkGreen
    }
    else {
        $script:fallos++
        Write-Host ("  FALLA {0} -> {1} (esperado {2})" -f $Descripcion, $Valor, $Esperado) -ForegroundColor Red
    }
}

function Login {
    param([string]$Correo)

    $r = Api 'POST' '/api/auth/login' (@{ correo = $Correo; contrasena = 'ClubBeat2026' } | ConvertTo-Json)
    if ($r.Codigo -ne 200) { throw "No se pudo iniciar sesion como $Correo ($($r.Codigo)): $($r.Texto)" }
    return $r.Json.token
}

function Registrar {
    param([string]$Nombre, [string]$Correo)

    $r = Api 'POST' '/api/auth/registro' (@{ nombre = $Nombre; correo = $Correo; contrasena = 'ClubBeat2026' } | ConvertTo-Json)
    if ($r.Codigo -eq 201) { return $r.Json.token }
    if ($r.Codigo -eq 409) { return Login $Correo }
    throw "Registro fallido para $Correo ($($r.Codigo)): $($r.Texto)"
}

Write-Host "`n== Preparacion ==" -ForegroundColor Cyan
$admin = Login 'demo@clubbeat.local'
Write-Host "  admin demo listo"

$sufijo = (Get-Date -Format 'HHmmss') + (Get-Random -Minimum 100 -Maximum 999)
$correoDj = "dj.$sufijo@clubbeat.local"
$correoAsistente = "asistente.$sufijo@clubbeat.local"
$correoAsistente2 = "asistente2.$sufijo@clubbeat.local"
$correoIntruso = "intruso.$sufijo@clubbeat.local"

$dj = Registrar 'DJ Fase4' $correoDj
$asistente = Registrar 'Asistente Fase4' $correoAsistente
$asistente2 = Registrar 'Asistente Dos Fase4' $correoAsistente2
$intruso = Registrar 'Intruso Fase4' $correoIntruso
Write-Host "  usuarios de prueba listos"

$discotecas = (Api 'GET' '/api/discotecas' $null $admin).Json
$idDiscoteca = ($discotecas | Where-Object { $_.nombre -eq 'ClubBeat Demo' }).idDiscoteca
Verificar 'discotecas visibles' @($discotecas).Count 1
Verificar 'rol del admin demo' $discotecas[0].miRol 'ADMIN_DISCOTECA'

$salas = (Api 'GET' "/api/discotecas/$idDiscoteca/salas" $null $admin).Json
$idSala = ($salas | Where-Object { $_.nombre -eq 'Sala Principal' }).idSala
Verificar 'sala principal disponible' ($null -ne $idSala) $true

Write-Host "`n== Membresia y asignacion de DJ ==" -ForegroundColor Cyan
$miembro = Api 'POST' "/api/discotecas/$idDiscoteca/miembros" (@{ correo = $correoDj; rol = 'DJ'; idsSalas = @($idSala) } | ConvertTo-Json) $admin
Verificar 'admin asigna DJ' $miembro.Codigo 200
Verificar 'admin no puede asignar rol invalido' (Api 'POST' "/api/discotecas/$idDiscoteca/miembros" (@{ correo = $correoDj; rol = 'SUPER' } | ConvertTo-Json) $admin).Codigo 400
Verificar 'asistente no asigna membresia' (Api 'POST' "/api/discotecas/$idDiscoteca/miembros" (@{ correo = $correoAsistente; rol = 'DJ'; idsSalas = @($idSala) } | ConvertTo-Json) $asistente).Codigo 403

$dj = Login $correoDj
$salasDj = (Api 'GET' '/api/dj/salas' $null $dj).Json
Verificar 'DJ ve su sala asignada' @($salasDj).Count 1
Verificar 'la sala asignada es la correcta' $salasDj[0].idSala $idSala
$salasConDj = (Api 'GET' "/api/discotecas/$idDiscoteca/dj-salas" $null $admin).Json
$filaDj = $salasConDj | Where-Object { $_.idSala -eq $idSala }
Verificar 'admin ve el DJ de la sala' $filaDj.correoDJ $correoDj

Verificar 'admin quita al DJ de la sala' (Api 'DELETE' "/api/discotecas/$idDiscoteca/salas/$idSala/dj" $null $admin).Codigo 200
Verificar 'DJ sin sala no crea sesion' (Api 'POST' '/api/sesiones' (@{ idSala = $idSala; nombre = 'Sin sala' } | ConvertTo-Json) $dj).Codigo 403
Verificar 'admin reasigna el DJ a la sala' (Api 'POST' "/api/discotecas/$idDiscoteca/salas/$idSala/dj" (@{ correo = $correoDj } | ConvertTo-Json) $admin).Codigo 200

Write-Host "`n== Creacion y apertura ==" -ForegroundColor Cyan
Verificar 'asistente no puede crear sesion' (Api 'POST' '/api/sesiones' (@{ idSala = $idSala; nombre = 'No autorizada' } | ConvertTo-Json) $asistente).Codigo 403
Verificar 'nombre vacio rechazado' (Api 'POST' '/api/sesiones' (@{ idSala = $idSala; nombre = '   ' } | ConvertTo-Json) $dj).Codigo 400

$creada = Api 'POST' '/api/sesiones' (@{ idSala = $idSala; nombre = "Noche $sufijo" } | ConvertTo-Json) $dj
Verificar 'DJ crea sesion' $creada.Codigo 201
$idSesion = $creada.Json.idSesion

$detalle = (Api 'GET' "/api/sesiones/$idSesion" $null $dj).Json
Verificar 'estado inicial' $detalle.sesion.estado 'PROGRAMADA'
Verificar 'discoteca del detalle' $detalle.sesion.discoteca 'ClubBeat Demo'
Verificar 'sala del detalle' $detalle.sesion.sala 'Sala Principal'

$abierta = Api 'POST' "/api/sesiones/$idSesion/abrir" $null $dj
Verificar 'abrir sesion' $abierta.Codigo 200
$codigo = $abierta.Json.codigo
Verificar 'codigo de 6 caracteres' $codigo.Length 6
Verificar 'reabrir sesion activa rechazado' (Api 'POST' "/api/sesiones/$idSesion/abrir" $null $dj).Codigo 400

$segunda = (Api 'POST' '/api/sesiones' (@{ idSala = $idSala; nombre = "Segunda $sufijo" } | ConvertTo-Json) $dj).Json.idSesion
Verificar 'no se abre otra sesion en la misma sala' (Api 'POST' "/api/sesiones/$segunda/abrir" $null $dj).Codigo 409

Write-Host "`n== Ingreso de asistentes ==" -ForegroundColor Cyan
Verificar 'codigo inexistente rechazado' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = 'ZZZZZZ' } | ConvertTo-Json) $asistente).Codigo 400

$primerIngreso = Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigo.ToLower().Insert(3, '-') } | ConvertTo-Json) $asistente
Verificar 'codigo normalizado (minusculas y guiones)' $primerIngreso.Codigo 200
Verificar 'primer ingreso no es reingreso' $primerIngreso.Json.esReingreso $false

$reingreso = Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigo } | ConvertTo-Json) $asistente
Verificar 'ingreso idempotente' $reingreso.Codigo 200
Verificar 'no duplica participacion' $reingreso.Json.idParticipacion $primerIngreso.Json.idParticipacion

$participantes = (Api 'GET' "/api/sesiones/$idSesion/participantes" $null $dj).Json
Verificar 'participantes activos' @($participantes | Where-Object { $_.estado -eq 'ACTIVA' }).Count 1
Verificar 'intruso no ve participantes' (Api 'GET' "/api/sesiones/$idSesion/participantes" $null $intruso).Codigo 403
$crudo = (Api 'GET' "/api/sesiones/$idSesion" $null $dj).Texto
Verificar 'el codigo en claro no se vuelve a exponer' ($crudo -notmatch $codigo) $true

Write-Host "`n== Regeneracion del codigo ==" -ForegroundColor Cyan
$regenerada = Api 'POST' "/api/sesiones/$idSesion/codigo" $null $dj
Verificar 'regenerar codigo' $regenerada.Codigo 200
$codigoNuevo = $regenerada.Json.codigo
Verificar 'codigo nuevo de 6 caracteres' $codigoNuevo.Length 6
Verificar 'el codigo cambia al regenerar' ($codigoNuevo -ne $codigo) $true
Verificar 'codigo anterior rechazado' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigo } | ConvertTo-Json) $intruso).Codigo 400
Verificar 'segundo asistente ingresa con el codigo nuevo' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigoNuevo } | ConvertTo-Json) $asistente2).Codigo 200

Write-Host "`n== Pausa y reanudacion ==" -ForegroundColor Cyan
Verificar 'pausar' (Api 'POST' "/api/sesiones/$idSesion/pausar" $null $dj).Codigo 204
Verificar 'ingreso rechazado en pausa' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigoNuevo } | ConvertTo-Json) $intruso).Codigo 400
Verificar 'reanudar' (Api 'POST' "/api/sesiones/$idSesion/reanudar" $null $dj).Codigo 204
Verificar 'intruso ingresa tras reanudar' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigoNuevo } | ConvertTo-Json) $intruso).Codigo 200

Write-Host "`n== Bloqueo de participantes ==" -ForegroundColor Cyan
$idParticipacion = $primerIngreso.Json.idParticipacion
Verificar 'asistente no puede bloquear' (Api 'POST' "/api/sesiones/$idSesion/participantes/$idParticipacion/bloquear" $null $asistente).Codigo 403
Verificar 'DJ bloquea participante' (Api 'POST' "/api/sesiones/$idSesion/participantes/$idParticipacion/bloquear" $null $dj).Codigo 204
Verificar 'bloqueado no puede reingresar' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigoNuevo } | ConvertTo-Json) $asistente).Codigo 403
$participantes = (Api 'GET' "/api/sesiones/$idSesion/participantes" $null $dj).Json
Verificar 'el bloqueado conserva su estado' (($participantes | Where-Object { $_.idParticipacion -eq $idParticipacion }).estado) 'BLOQUEADA'

Write-Host "`n== Sala ocupada y cierre ==" -ForegroundColor Cyan
Verificar 'no se puede abrir otra sesion en la misma sala' (Api 'POST' "/api/sesiones/$segunda/abrir" $null $dj).Codigo 409
Verificar 'cancelar sesion programada' (Api 'POST' "/api/sesiones/$segunda/cancelar" $null $dj).Codigo 204
Verificar 'no se cancela dos veces' (Api 'POST' "/api/sesiones/$segunda/cancelar" $null $dj).Codigo 400

Verificar 'cerrar sesion' (Api 'POST' "/api/sesiones/$idSesion/cerrar" $null $dj).Codigo 204
$cerrada = (Api 'GET' "/api/sesiones/$idSesion" $null $dj).Json
Verificar 'estado final' $cerrada.sesion.estado 'FINALIZADA'
Verificar 'codigo invalidado' ($null -eq $cerrada.sesion.expiracionCodigo) $true

$finales = (Api 'GET' "/api/sesiones/$idSesion/participantes" $null $dj).Json
Verificar 'el cierre retira a los participantes activos' @($finales | Where-Object { $_.estado -eq 'ACTIVA' }).Count 0
Verificar 'el cierre conserva a los bloqueados' @($finales | Where-Object { $_.estado -eq 'BLOQUEADA' }).Count 1
Verificar 'el detalle posterior al cierre exige participacion vigente' (Api 'GET' "/api/sesiones/$idSesion" $null $asistente2).Codigo 403

Write-Host "`n== Liberacion administrativa ==" -ForegroundColor Cyan
$tercera = (Api 'POST' '/api/sesiones' (@{ idSala = $idSala; nombre = "Tercera $sufijo" } | ConvertTo-Json) $dj).Json.idSesion
$abiertaTercera = Api 'POST' "/api/sesiones/$tercera/abrir" $null $dj
Verificar 'abrir tercera sesion' $abiertaTercera.Codigo 200
Verificar 'otro asistente ingresa a la tercera' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $abiertaTercera.Json.codigo } | ConvertTo-Json) $asistente2).Codigo 200
Verificar 'el DJ no puede liberar' (Api 'POST' "/api/sesiones/$tercera/liberar" $null $dj).Codigo 403
Verificar 'el admin libera la sesion' (Api 'POST' "/api/sesiones/$tercera/liberar" $null $admin).Codigo 204
$liberada = (Api 'GET' "/api/sesiones/$tercera" $null $dj).Json
Verificar 'estado tras liberar' $liberada.sesion.estado 'CANCELADA'
Verificar 'codigo invalidado al liberar' ($null -eq $liberada.sesion.expiracionCodigo) $true
$participantesTercera = (Api 'GET' "/api/sesiones/$tercera/participantes" $null $admin).Json
Verificar 'la liberacion retira a los activos' @($participantesTercera | Where-Object { $_.estado -eq 'RETIRADA' }).Count 1
Verificar 'no se libera dos veces' (Api 'POST' "/api/sesiones/$tercera/liberar" $null $admin).Codigo 400

Write-Host "`n== Listado por discoteca ==" -ForegroundColor Cyan
$sesionesDiscoteca = (Api 'GET' "/api/discotecas/$idDiscoteca/sesiones" $null $dj).Json
Verificar 'la sesion aparece en el listado' @($sesionesDiscoteca | Where-Object { $_.idSesion -eq $idSesion }).Count 1

Write-Host "`n== Resultado ==" -ForegroundColor Cyan
if ($script:fallos -eq 0) {
    Write-Host "  Todas las verificaciones pasaron." -ForegroundColor Green
    exit 0
}

Write-Host "  $($script:fallos) verificacion(es) fallaron." -ForegroundColor Red
exit 1
