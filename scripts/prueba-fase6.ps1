# Prueba real de la Fase 6: ronda de desempate, congelacion y cierre automatico.
# Adaptacion de scripts/prueba-fase2.ps1 (legado) a la API Spring Boot.
# Requiere la API escuchando (por defecto http://localhost:8080) y psql para
# ajustar la duracion de la ronda durante la comprobacion del cierre automatico.
param(
    [string]$Base = "http://localhost:8080",
    [string]$DbHost = "localhost",
    [int]$DbPort = 5433,
    [string]$DbUser = "postgres",
    [string]$DbPassword = "clubbeat",
    [string]$DbName = "clubbeat_v2"
)

$ErrorActionPreference = "Stop"
$tmp = Join-Path $env:TEMP "clubbeat-v2-f6.json"
$script:fallos = 0
$script:intervaloOriginal = 60
$script:duracionOriginal = 90

function Api {
    param([string]$Metodo, [string]$Ruta, [string]$Cuerpo, [string]$Token)

    $cargs = @('-s', '-o', $tmp, '-w', '%{http_code}', '-X', $Metodo, "$Base$Ruta")
    if ($Cuerpo) {
        # PowerShell 5.1 destroza las comillas al pasar JSON a un ejecutable nativo.
        $archivoCuerpo = Join-Path $env:TEMP "clubbeat-v2-f6-body.json"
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

function VerificarCodigo {
    param([string]$Descripcion, $Respuesta, [int]$Codigo, [string]$CodigoError)

    Verificar "$Descripcion (HTTP)" $Respuesta.Codigo $Codigo
    if ($CodigoError) {
        Verificar "$Descripcion (codigo)" $Respuesta.Json.codigo $CodigoError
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

function BuscarPsql {
    $comando = Get-Command psql -ErrorAction SilentlyContinue
    if ($comando) { return $comando.Source }

    $local = Join-Path $env:LOCALAPPDATA 'clubbeat\pgsql\bin\psql.exe'
    if (Test-Path $local) { return $local }

    throw "No se encontro psql. Indique su ruta en PATH o ajuste la duracion manualmente."
}

function EjecutarSql {
    param([string]$Sql)

    $psql = BuscarPsql
    $previo = $env:PGPASSWORD
    $env:PGPASSWORD = $DbPassword
    try {
        & $psql -h $DbHost -p $DbPort -U $DbUser -d $DbName -v ON_ERROR_STOP=1 -tAc $Sql | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "psql devolvio el codigo $LASTEXITCODE al ejecutar: $Sql" }
    }
    finally {
        $env:PGPASSWORD = $previo
    }
}

function LeerEntero {
    param([string]$Sql)

    $psql = BuscarPsql
    $previo = $env:PGPASSWORD
    $env:PGPASSWORD = $DbPassword
    try {
        $valor = & $psql -h $DbHost -p $DbPort -U $DbUser -d $DbName -tAc $Sql
        return [int]$valor
    }
    finally {
        $env:PGPASSWORD = $previo
    }
}

function LeerIntervalo {
    return LeerEntero "SELECT segundos_entre_propuestas FROM configuracion_propuesta WHERE id_configuracion = 1"
}

function LeerDuracion {
    return LeerEntero "SELECT duracion_desempate_segundos FROM configuracion_propuesta WHERE id_configuracion = 1"
}

function ConfigurarIntervalo {
    param([int]$Segundos)

    EjecutarSql "UPDATE configuracion_propuesta SET segundos_entre_propuestas = $Segundos WHERE id_configuracion = 1"
}

function ConfigurarDuracion {
    param([int]$Segundos)

    EjecutarSql "UPDATE configuracion_propuesta SET duracion_desempate_segundos = $Segundos WHERE id_configuracion = 1"
}

function CrearCancion {
    param([string]$Token, [string]$Titulo, [string]$Artista)

    $r = Api 'POST' '/api/canciones' (@{ titulo = $Titulo; artista = $Artista } | ConvertTo-Json) $Token
    if ($r.Codigo -ne 201 -and $r.Codigo -ne 200) { throw "No se pudo crear la cancion '$Titulo' ($($r.Codigo)): $($r.Texto)" }
    return $r.Json.idCancion
}

function Proponer {
    param([string]$Token, [int]$IdSesion, [int]$IdCancion)

    return Api 'POST' "/api/sesiones/$IdSesion/propuestas" (@{ idCancion = $IdCancion } | ConvertTo-Json) $Token
}

function Decidir {
    param([string]$Token, [int]$IdSesion, [int]$IdPropuesta, [string]$Accion)

    return Api 'POST' "/api/sesiones/$IdSesion/propuestas/$IdPropuesta/decision" (@{ accion = $Accion } | ConvertTo-Json) $Token
}

function Votar {
    param([string]$Token, [int]$IdSesion, [int]$IdPropuesta)

    return Api 'POST' "/api/sesiones/$IdSesion/propuestas/$IdPropuesta/votos" $null $Token
}

function AbrirDesempate {
    param([string]$Token, [int]$IdSesion, $Ids)

    if ($null -eq $Ids) {
        return Api 'POST' "/api/sesiones/$IdSesion/desempate" $null $Token
    }
    return Api 'POST' "/api/sesiones/$IdSesion/desempate" (@{ idPropuestas = @($Ids) } | ConvertTo-Json) $Token
}

function ConsultarDesempate {
    param([string]$Token, [int]$IdSesion)

    return Api 'GET' "/api/sesiones/$IdSesion/desempate" $null $Token
}

function VotarDesempate {
    param([string]$Token, [int]$IdSesion, [int]$IdRonda, [int]$IdPropuesta)

    return Api 'POST' "/api/sesiones/$IdSesion/desempate/$IdRonda/votos" (@{ idPropuesta = $IdPropuesta } | ConvertTo-Json) $Token
}

function CerrarDesempate {
    param([string]$Token, [int]$IdSesion, [int]$IdRonda)

    return Api 'POST' "/api/sesiones/$IdSesion/desempate/$IdRonda/cerrar" $null $Token
}

function FilaRanking {
    param($Ranking, [int]$IdPropuesta)

    return @($Ranking.propuestas | Where-Object { $_.idPropuesta -eq $IdPropuesta })[0]
}

function SesionActiva {
    param([string]$Dj, [string[]]$Asistentes, [string]$Nombre)

    $creada = Api 'POST' '/api/sesiones' (@{ idSala = $script:idSala; nombre = $Nombre } | ConvertTo-Json) $Dj
    if ($creada.Codigo -ne 201) { throw "No se pudo crear la sesion '$Nombre' ($($creada.Codigo)): $($creada.Texto)" }

    $idSesion = $creada.Json.idSesion
    $abierta = Api 'POST' "/api/sesiones/$idSesion/abrir" $null $Dj
    if ($abierta.Codigo -ne 200) { throw "No se pudo abrir la sesion '$Nombre' ($($abierta.Codigo)): $($abierta.Texto)" }
    $codigo = $abierta.Json.codigo

    foreach ($token in $Asistentes) {
        $ingreso = Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigo } | ConvertTo-Json) $token
        if ($ingreso.Codigo -ne 200) { throw "No se pudo ingresar a la sesion '$Nombre' ($($ingreso.Codigo)): $($ingreso.Texto)" }
    }

    return [pscustomobject]@{ IdSesion = $idSesion; Codigo = $codigo }
}

function PrepararEmpate {
    param([string]$Dj, [string]$A, [string]$B, [int]$IdSesion, [string]$Marca)

    $idC1 = CrearCancion $A "Antigua $Marca" 'Artista Uno'
    $idC2 = CrearCancion $B "Nueva $Marca" 'Artista Dos'
    $idP1 = (Proponer $A $IdSesion $idC1).Json.idPropuesta
    $idP2 = (Proponer $B $IdSesion $idC2).Json.idPropuesta

    Decidir $Dj $IdSesion $idP1 'APROBAR' | Out-Null
    Decidir $Dj $IdSesion $idP2 'APROBAR' | Out-Null
    Votar $A $IdSesion $idP1 | Out-Null
    Votar $B $IdSesion $idP2 | Out-Null

    return [pscustomobject]@{ IdP1 = $idP1; IdP2 = $idP2 }
}

try {
    Write-Host "`n== Preparacion ==" -ForegroundColor Cyan
    $admin = Login 'demo@clubbeat.local'
    $sufijo = (Get-Date -Format 'HHmmss') + (Get-Random -Minimum 100 -Maximum 999)
    $marca = "F6$sufijo"

    $correoDj = "dj.f6.$sufijo@clubbeat.local"
    $correoA = "a.f6.$sufijo@clubbeat.local"
    $correoB = "b.f6.$sufijo@clubbeat.local"
    $correoC = "c.f6.$sufijo@clubbeat.local"
    $correoIntruso = "x.f6.$sufijo@clubbeat.local"

    $dj = Registrar 'DJ Fase6' $correoDj
    $asistenteA = Registrar 'Asistente A Fase6' $correoA
    $asistenteB = Registrar 'Asistente B Fase6' $correoB
    $asistenteC = Registrar 'Asistente C Fase6' $correoC
    $intruso = Registrar 'Intruso Fase6' $correoIntruso
    Write-Host "  usuarios de prueba listos"

    $discotecas = @((Api 'GET' '/api/discotecas' $null $admin).Json)
    $idDiscoteca = ($discotecas | Where-Object { $_.nombre -eq 'ClubBeat Demo' }).idDiscoteca
    $salas = @((Api 'GET' "/api/discotecas/$idDiscoteca/salas" $null $admin).Json)
    $script:idSala = ($salas | Where-Object { $_.nombre -eq 'Sala Principal' }).idSala
    Verificar 'sala principal disponible' ($null -ne $script:idSala) $true

    $script:intervaloOriginal = LeerIntervalo
    $script:duracionOriginal = LeerDuracion
    ConfigurarIntervalo 0

    Write-Host "`n== Membresia y sesiones ==" -ForegroundColor Cyan
    Verificar 'admin asigna DJ' (Api 'POST' "/api/discotecas/$idDiscoteca/miembros" (@{ correo = $correoDj; rol = 'DJ'; idsSalas = @($script:idSala) } | ConvertTo-Json) $admin).Codigo 200
    $dj = Login $correoDj

    $sManual = SesionActiva $dj @($asistenteA, $asistenteB, $asistenteC) "Fase6 manual $sufijo"
    $idManual = $sManual.IdSesion

    Write-Host "`n== Apertura automatica y congelacion ==" -ForegroundColor Cyan
    $manual = PrepararEmpate $dj $asistenteA $asistenteB $idManual $marca

    $ranking = (Api 'GET' "/api/sesiones/$idManual/propuestas" $null $dj).Json
    Verificar 'empate detectado en P1' (FilaRanking $ranking $manual.IdP1).empate $true
    Verificar 'empate detectado en P2' (FilaRanking $ranking $manual.IdP2).empate $true

    $ronda = AbrirDesempate $dj $idManual $null
    VerificarCodigo 'DJ abre desempate automatico' $ronda 200 $null
    $idRonda = $ronda.Json.idRonda
    Verificar 'dos candidatas congeladas' @($ronda.Json.candidatas).Count 2
    Verificar 'primera candidata es la mas votada' @($ronda.Json.candidatas)[0].idPropuesta $manual.IdP1
    Verificar 'fecha de cierre prevista informada' ($null -ne $ronda.Json.fechaCierrePrevista) $true

    $consulta = ConsultarDesempate $dj $idManual
    Verificar 'consulta devuelve la ronda abierta' $consulta.Json.ronda.estado 'ABIERTA'
    Verificar 'segundos restantes dentro del plazo' (($consulta.Json.ronda.segundosRestantes -ge 1) -and ($consulta.Json.ronda.segundosRestantes -le 90)) $true
    Verificar 'consulta devuelve dos candidatas' @($consulta.Json.candidatas).Count 2

    VerificarCodigo 'la votacion normal queda congelada' (Votar $asistenteC $idManual $manual.IdP1) 409 'sql_51006'
    VerificarCodigo 'no se abre una segunda ronda' (AbrirDesempate $dj $idManual $null) 409 'sql_52107'
    VerificarCodigo 'solo el DJ abre el desempate' (AbrirDesempate $asistenteA $idManual $null) 403 'sql_52021'

    Write-Host "`n== Votos de desempate ==" -ForegroundColor Cyan
    Verificar 'A vota su candidata' (VotarDesempate $asistenteA $idManual $idRonda $manual.IdP1).Codigo 204
    VerificarCodigo 'A no vota dos veces' (VotarDesempate $asistenteA $idManual $idRonda $manual.IdP2) 409 'sql_52109'
    Verificar 'C vota la otra candidata' (VotarDesempate $asistenteC $idManual $idRonda $manual.IdP2).Codigo 204
    VerificarCodigo 'candidata inexistente' (VotarDesempate $asistenteC $idManual $idRonda 999999) 400 'sql_52110'
    VerificarCodigo 'intruso no vota' (VotarDesempate $intruso $idManual $idRonda $manual.IdP1) 403 'sql_52106'

    $consulta = ConsultarDesempate $asistenteA $idManual
    Verificar 'la ronda sigue abierta' $consulta.Json.ronda.estado 'ABIERTA'
    $miVoto = @($consulta.Json.candidatas | Where-Object { $_.miVoto -eq $true })[0]
    Verificar 'mi voto se informa' $miVoto.idPropuesta $manual.IdP1
    Verificar 'votos de la candidata' $miVoto.votos 1
    VerificarCodigo 'intruso no consulta' (ConsultarDesempate $intruso $idManual) 403 'sql_52021'

    Write-Host "`n== Cierre manual y ganadora mas antigua ==" -ForegroundColor Cyan
    VerificarCodigo 'un asistente no cierra la ronda' (CerrarDesempate $asistenteA $idManual $idRonda) 403 'sql_52021'

    $cierre = CerrarDesempate $dj $idManual $idRonda
    Verificar 'el DJ cierra la ronda' $cierre.Codigo 200
    Verificar 'resultado con dos filas' @($cierre.Json).Count 2
    Verificar 'una sola ganadora' @($cierre.Json | Where-Object { $_.ganadora -eq $true }).Count 1
    Verificar 'gana la propuesta mas antigua' @($cierre.Json | Where-Object { $_.ganadora -eq $true })[0].idPropuesta $manual.IdP1

    $consulta = ConsultarDesempate $dj $idManual
    Verificar 'la ronda queda cerrada' $consulta.Json.ronda.estado 'CERRADA'
    Verificar 'sin segundos restantes al cerrar' $consulta.Json.ronda.segundosRestantes 0
    Verificar 'la ganadora se informa en la consulta' @($consulta.Json.candidatas | Where-Object { $_.ganadora -eq $true })[0].idPropuesta $manual.IdP1

    $ranking = (Api 'GET' "/api/sesiones/$idManual/propuestas" $null $dj).Json
    Verificar 'la ganadora no se encola sola' (FilaRanking $ranking $manual.IdP1).estado 'APROBADA'
    Verificar 'la votacion normal sigue cerrada' (FilaRanking $ranking $manual.IdP1).estadoVotacion 'CERRADA'

    VerificarCodigo 'no se cierra dos veces' (CerrarDesempate $dj $idManual $idRonda) 409 'sql_52108'
    VerificarCodigo 'no se vota en ronda cerrada' (VotarDesempate $asistenteB $idManual $idRonda $manual.IdP1) 409 'sql_52108'
    VerificarCodigo 'sesion inexistente al abrir' (AbrirDesempate $dj 999999 $null) 404 'sql_52105'

    Write-Host "`n== Cerrar la sesion cierra la ronda abierta ==" -ForegroundColor Cyan
    $idCierreA = CrearCancion $asistenteA "Cierre A $marca" 'Artista Cierre Uno'
    $idCierreB = CrearCancion $asistenteB "Cierre B $marca" 'Artista Cierre Dos'
    $idP5 = (Proponer $asistenteA $idManual $idCierreA).Json.idPropuesta
    $idP6 = (Proponer $asistenteB $idManual $idCierreB).Json.idPropuesta
    Decidir $dj $idManual $idP5 'APROBAR' | Out-Null
    Decidir $dj $idManual $idP6 'APROBAR' | Out-Null
    Votar $asistenteA $idManual $idP5 | Out-Null
    Votar $asistenteB $idManual $idP6 | Out-Null

    $rondaCierre = AbrirDesempate $dj $idManual $null
    Verificar 'ronda abierta antes de cerrar la sesion' $rondaCierre.Codigo 200
    Verificar 'el DJ cierra la sesion' (Api 'POST' "/api/sesiones/$idManual/cerrar" $null $dj).Codigo 204
    $consultaCierre = ConsultarDesempate $dj $idManual
    Verificar 'el cierre de sesion cierra la ronda' $consultaCierre.Json.ronda.estado 'CERRADA'
    Verificar 'la ronda cerrada conserva su ganadora' @($consultaCierre.Json.candidatas | Where-Object { $_.ganadora -eq $true })[0].idPropuesta $idP5

    Write-Host "`n== Sin empate y candidatas invalidas ==" -ForegroundColor Cyan
    $sAuto = SesionActiva $dj @($asistenteA, $asistenteB) "Fase6 automatico $sufijo"
    $idAuto = $sAuto.IdSesion
    $idCS1 = CrearCancion $asistenteA "Unica $marca" 'Artista Solo'
    $idCS2 = CrearCancion $asistenteB "Pendiente $marca" 'Artista Pendiente'
    $idPS1 = (Proponer $asistenteA $idAuto $idCS1).Json.idPropuesta
    $idPS2 = (Proponer $asistenteB $idAuto $idCS2).Json.idPropuesta
    Decidir $dj $idAuto $idPS1 'APROBAR' | Out-Null
    Votar $asistenteA $idAuto $idPS1 | Out-Null
    Votar $asistenteB $idAuto $idPS1 | Out-Null

    VerificarCodigo 'sin empate no se abre' (AbrirDesempate $dj $idAuto $null) 409 'sql_52111'
    VerificarCodigo 'candidata pendiente rechazada' (AbrirDesempate $dj $idAuto @($idPS1, $idPS2)) 400 'sql_52110'
    VerificarCodigo 'candidata de otra sesion rechazada' (AbrirDesempate $dj $idAuto @($idPS1, $manual.IdP1)) 400 'sql_52110'

    Write-Host "`n== Cierre automatico de la ronda vencida ==" -ForegroundColor Cyan
    ConfigurarDuracion 10
    $auto = PrepararEmpate $dj $asistenteA $asistenteB $idAuto $marca
    $rondaAuto = AbrirDesempate $dj $idAuto $null
    Verificar 'ronda automatica abierta' $rondaAuto.Codigo 200
    Verificar 'dos candidatas en la ronda automatica' @($rondaAuto.Json.candidatas).Count 2
    $idRondaAuto = $rondaAuto.Json.idRonda
    Verificar 'duracion de 10 segundos aplicada' ((ConsultarDesempate $dj $idAuto).Json.ronda.segundosRestantes -le 10) $true

    $estadoAuto = 'ABIERTA'
    $limite = (Get-Date).AddSeconds(45)
    while ($estadoAuto -eq 'ABIERTA' -and (Get-Date) -lt $limite) {
        Start-Sleep -Seconds 2
        $estadoAuto = (ConsultarDesempate $dj $idAuto).Json.ronda.estado
    }
    Verificar 'el planificador cierra la ronda vencida' $estadoAuto 'CERRADA'

    $consultaAuto = ConsultarDesempate $dj $idAuto
    Verificar 'la ganadora automatica es la mas antigua' @($consultaAuto.Json.candidatas | Where-Object { $_.ganadora -eq $true })[0].idPropuesta $auto.IdP1
    VerificarCodigo 'no se cierra a mano una ronda vencida' (CerrarDesempate $dj $idAuto $idRondaAuto) 409 'sql_52108'
    ConfigurarDuracion $script:duracionOriginal
    Verificar 'cerrar la sesion automatica' (Api 'POST' "/api/sesiones/$idAuto/cerrar" $null $dj).Codigo 204
}
finally {
    try { ConfigurarIntervalo $script:intervaloOriginal } catch { Write-Host "  aviso: no se pudo restaurar el intervalo: $($_.Exception.Message)" -ForegroundColor Yellow }
    try { ConfigurarDuracion $script:duracionOriginal } catch { Write-Host "  aviso: no se pudo restaurar la duracion: $($_.Exception.Message)" -ForegroundColor Yellow }
}

Write-Host "`n== Resultado ==" -ForegroundColor Cyan
if ($script:fallos -eq 0) {
    Write-Host "  Todas las verificaciones pasaron." -ForegroundColor Green
    exit 0
}

Write-Host "  $($script:fallos) verificacion(es) fallaron." -ForegroundColor Red
exit 1
