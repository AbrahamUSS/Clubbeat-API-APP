# Prueba real de la Fase 5: canciones, propuestas, votos, decisiones y cola.
# Adaptacion de scripts/prueba-fase2.ps1 (legado) a la API Spring Boot.
# Requiere la API escuchando (por defecto http://localhost:8080) y psql solo
# para bajar el intervalo entre propuestas durante la comprobacion del limite.
param(
    [string]$Base = "http://localhost:8080",
    [string]$DbHost = "localhost",
    [int]$DbPort = 5433,
    [string]$DbUser = "postgres",
    [string]$DbPassword = "clubbeat",
    [string]$DbName = "clubbeat_v2"
)

$ErrorActionPreference = "Stop"
$tmp = Join-Path $env:TEMP "clubbeat-v2-f5.json"
$script:fallos = 0
$script:intervaloOriginal = 60

function Api {
    param([string]$Metodo, [string]$Ruta, [string]$Cuerpo, [string]$Token)

    $cargs = @('-s', '-o', $tmp, '-w', '%{http_code}', '-X', $Metodo, "$Base$Ruta")
    if ($Cuerpo) {
        # PowerShell 5.1 destroza las comillas al pasar JSON a un ejecutable nativo.
        $archivoCuerpo = Join-Path $env:TEMP "clubbeat-v2-f5-body.json"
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

    throw "No se encontro psql. Indique su ruta en PATH o ajuste el intervalo manualmente."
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

function LeerIntervalo {
    $psql = BuscarPsql
    $previo = $env:PGPASSWORD
    $env:PGPASSWORD = $DbPassword
    try {
        $valor = & $psql -h $DbHost -p $DbPort -U $DbUser -d $DbName -tAc `
            "SELECT segundos_entre_propuestas FROM configuracion_propuesta WHERE id_configuracion = 1"
        return [int]$valor
    }
    finally {
        $env:PGPASSWORD = $previo
    }
}

function ConfigurarIntervalo {
    param([int]$Segundos)

    EjecutarSql "UPDATE configuracion_propuesta SET segundos_entre_propuestas = $Segundos WHERE id_configuracion = 1"
}

function Proponer {
    param([string]$Token, [int]$IdSesion, [int]$IdCancion)

    return Api 'POST' "/api/sesiones/$IdSesion/propuestas" (@{ idCancion = $IdCancion } | ConvertTo-Json) $Token
}

function Decidir {
    param([string]$Token, [int]$IdSesion, [int]$IdPropuesta, [string]$Accion, [string]$Motivo)

    $cuerpo = if ($Motivo) {
        @{ accion = $Accion; motivo = $Motivo } | ConvertTo-Json
    }
    else {
        @{ accion = $Accion } | ConvertTo-Json
    }
    return Api 'POST' "/api/sesiones/$IdSesion/propuestas/$IdPropuesta/decision" $cuerpo $Token
}

function Votar {
    param([string]$Token, [int]$IdSesion, [int]$IdPropuesta)

    return Api 'POST' "/api/sesiones/$IdSesion/propuestas/$IdPropuesta/votos" $null $Token
}

function FilaRanking {
    param($Ranking, [int]$IdPropuesta)

    return @($Ranking.propuestas | Where-Object { $_.idPropuesta -eq $IdPropuesta })[0]
}

try {
    Write-Host "`n== Preparacion ==" -ForegroundColor Cyan
    $admin = Login 'demo@clubbeat.local'
    $sufijo = (Get-Date -Format 'HHmmss') + (Get-Random -Minimum 100 -Maximum 999)
    $marca = "F5$sufijo"

    $correoDj = "dj.f5.$sufijo@clubbeat.local"
    $correoA = "a.f5.$sufijo@clubbeat.local"
    $correoB = "b.f5.$sufijo@clubbeat.local"
    $correoIntruso = "x.f5.$sufijo@clubbeat.local"

    $dj = Registrar 'DJ Fase5' $correoDj
    $asistenteA = Registrar 'Asistente A Fase5' $correoA
    $asistenteB = Registrar 'Asistente B Fase5' $correoB
    $intruso = Registrar 'Intruso Fase5' $correoIntruso
    Write-Host "  usuarios de prueba listos"

    $discotecas = (Api 'GET' '/api/discotecas' $null $admin).Json
    $idDiscoteca = ($discotecas | Where-Object { $_.nombre -eq 'ClubBeat Demo' }).idDiscoteca
    $salas = (Api 'GET' "/api/discotecas/$idDiscoteca/salas" $null $admin).Json
    $idSala = ($salas | Where-Object { $_.nombre -eq 'Sala Principal' }).idSala
    Verificar 'sala principal disponible' ($null -ne $idSala) $true

    Write-Host "`n== Membresia y sesion ==" -ForegroundColor Cyan
    Verificar 'admin asigna DJ' (Api 'POST' "/api/discotecas/$idDiscoteca/miembros" (@{ correo = $correoDj; rol = 'DJ'; idsSalas = @($idSala) } | ConvertTo-Json) $admin).Codigo 200

    $dj = Login $correoDj
    $creada = Api 'POST' '/api/sesiones' (@{ idSala = $idSala; nombre = "Fase5 $sufijo" } | ConvertTo-Json) $dj
    Verificar 'crear sesion' $creada.Codigo 201
    $idSesion = $creada.Json.idSesion

    $abierta = Api 'POST' "/api/sesiones/$idSesion/abrir" $null $dj
    Verificar 'abrir sesion' $abierta.Codigo 200
    $codigoAcceso = $abierta.Json.codigo

    Verificar 'asistente A ingresa' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigoAcceso } | ConvertTo-Json) $asistenteA).Codigo 200
    Verificar 'asistente B ingresa' (Api 'POST' '/api/sesiones/ingresar' (@{ codigo = $codigoAcceso } | ConvertTo-Json) $asistenteB).Codigo 200

    Write-Host "`n== Catalogo de canciones ==" -ForegroundColor Cyan
    $c1 = Api 'POST' '/api/canciones' (@{ titulo = "La Tortura $marca"; artista = 'Shakira' } | ConvertTo-Json) $asistenteA
    Verificar 'crear cancion' $c1.Codigo 201
    Verificar 'cancion marcada como nueva' $c1.Json.esNueva $true
    $idC1 = $c1.Json.idCancion

    $c1bis = Api 'POST' '/api/canciones' (@{ titulo = "  la tortura $marca "; artista = 'SHAKIRA'; version = 'Original' } | ConvertTo-Json) $asistenteB
    Verificar 'duplicado devuelve la existente' $c1bis.Codigo 200
    Verificar 'mismo id en duplicado' $c1bis.Json.idCancion $idC1
    Verificar 'duplicado no es nuevo' $c1bis.Json.esNueva $false

    $c2 = Api 'POST' '/api/canciones' (@{ titulo = "Gasolina $marca"; artista = 'Daddy Yankee' } | ConvertTo-Json) $asistenteA
    $idC2 = $c2.Json.idCancion
    $c3 = Api 'POST' '/api/canciones' (@{ titulo = "Procura $marca"; artista = 'Chichi Peralta' } | ConvertTo-Json) $asistenteA
    $idC3 = $c3.Json.idCancion
    $c4 = Api 'POST' '/api/canciones' (@{ titulo = "Sin Pijama $marca"; artista = 'Becky G' } | ConvertTo-Json) $asistenteB
    $idC4 = $c4.Json.idCancion
    $c5 = Api 'POST' '/api/canciones' (@{ titulo = "Bailando $marca"; artista = 'Enrique Iglesias' } | ConvertTo-Json) $asistenteA
    $idC5 = $c5.Json.idCancion
    $c6 = Api 'POST' '/api/canciones' (@{ titulo = "La Bicicleta $marca"; artista = 'Carlos Vives' } | ConvertTo-Json) $asistenteA
    $idC6 = $c6.Json.idCancion

    $busqueda = @((Api 'GET' "/api/canciones?texto=$([uri]::EscapeDataString("LA TORTURA $marca"))" $null $asistenteA).Json)
    Verificar 'busqueda por texto' $busqueda.Count 1
    Verificar 'busqueda insensible a mayusculas' $busqueda[0].titulo "La Tortura $marca"

    $limite = @((Api 'GET' '/api/canciones?limite=500' $null $asistenteA).Json)
    Verificar 'limite maximo de 100 resultados' (($limite.Count -ge 1) -and ($limite.Count -le 100)) $true
    VerificarCodigo 'cancion sin titulo' (Api 'POST' '/api/canciones' (@{ titulo = '   '; artista = 'Artista' } | ConvertTo-Json) $asistenteA) 400 'cancion_requerida'
    VerificarCodigo 'duracion invalida' (Api 'POST' '/api/canciones' (@{ titulo = "Corta $marca"; artista = 'Artista'; duracionSegundos = 0 } | ConvertTo-Json) $asistenteA) 400 'sql_52120'
    Verificar 'cancion sin token rechazada' (Api 'GET' '/api/canciones' $null $null).Codigo 401

    Write-Host "`n== Propuestas y limites ==" -ForegroundColor Cyan
    $p1 = Proponer $asistenteA $idSesion $idC1
    Verificar 'A propone cancion' $p1.Codigo 201
    $idP1 = $p1.Json.idPropuesta
    Verificar 'propuesta devuelve la participacion' ($null -ne $p1.Json.idParticipacion) $true

    VerificarCodigo 'B no propone la misma cancion' (Proponer $asistenteB $idSesion $idC1) 409 'sql_52101'
    VerificarCodigo 'intervalo de 60 s entre propuestas' (Proponer $asistenteA $idSesion $idC2) 429 'sql_52103'
    VerificarCodigo 'intruso no propone' (Proponer $intruso $idSesion $idC1) 403 'sql_52106'
    VerificarCodigo 'cancion inexistente' (Proponer $asistenteA $idSesion 999999) 400 'sql_52104'
    $p4 = Proponer $asistenteB $idSesion $idC4
    Verificar 'B propone su primera cancion' $p4.Codigo 201
    $idP4 = $p4.Json.idPropuesta

    Write-Host "`n== Votos y ranking ==" -ForegroundColor Cyan
    VerificarCodigo 'no se vota antes de aprobar' (Votar $asistenteA $idSesion $idP1) 409 'sql_51006'
    Verificar 'DJ aprueba P1' (Decidir $dj $idSesion $idP1 'APROBAR' $null).Json.estado 'APROBADA'
    Verificar 'A vota P1' (Votar $asistenteA $idSesion $idP1).Codigo 204
    VerificarCodigo 'A no vota dos veces' (Votar $asistenteA $idSesion $idP1) 409 'sql_51007'
    Verificar 'B vota P1' (Votar $asistenteB $idSesion $idP1).Codigo 204
    VerificarCodigo 'intruso no vota' (Votar $intruso $idSesion $idP1) 403 'sql_52021'

    $ranking = (Api 'GET' "/api/sesiones/$idSesion/propuestas" $null $asistenteA).Json
    $filaP1 = FilaRanking $ranking $idP1
    Verificar 'votos contabilizados' $filaP1.totalVotos 2
    Verificar 'puesto 1' $filaP1.puesto 1
    Verificar 'votacion abierta tras aprobar' $filaP1.estadoVotacion 'ABIERTA'
    Verificar 'sin empate con una sola propuesta' $filaP1.empate $false
    Verificar 'mis votos devueltos' (@($ranking.misVotos) -contains $idP1) $true
    VerificarCodigo 'intruso no ve propuestas' (Api 'GET' "/api/sesiones/$idSesion/propuestas" $null $intruso) 403 'sql_52021'

    Write-Host "`n== Limite de 3 propuestas ==" -ForegroundColor Cyan
    $script:intervaloOriginal = LeerIntervalo
    ConfigurarIntervalo 0
    Verificar 'segunda propuesta de A' (Proponer $asistenteA $idSesion $idC2).Codigo 201
    $idP2 = @((Api 'GET' "/api/sesiones/$idSesion/propuestas" $null $asistenteA).Json.propuestas |
            Where-Object { $_.idCancion -eq $idC2 })[0].idPropuesta
    Verificar 'tercera propuesta de A' (Proponer $asistenteA $idSesion $idC3).Codigo 201
    $idP3 = @((Api 'GET' "/api/sesiones/$idSesion/propuestas" $null $asistenteA).Json.propuestas |
            Where-Object { $_.idCancion -eq $idC3 })[0].idPropuesta
    VerificarCodigo 'cuarta propuesta rechazada' (Proponer $asistenteA $idSesion $idC5) 409 'sql_52102'
    ConfigurarIntervalo $script:intervaloOriginal

    Write-Host "`n== Decisiones del DJ ==" -ForegroundColor Cyan
    VerificarCodigo 'POSPONER exige motivo' (Decidir $dj $idSesion $idP2 'POSPONER' $null) 400 'motivo_requerido'
    Verificar 'POSPONER con motivo' (Decidir $dj $idSesion $idP2 'POSPONER' 'El publico pidio otra').Json.estado 'POSPUESTA'
    Verificar 'APROBAR pospuesta' (Decidir $dj $idSesion $idP2 'APROBAR' $null).Json.estado 'APROBADA'
    Verificar 'ENCOLAR' (Decidir $dj $idSesion $idP2 'ENCOLAR' $null).Json.estado 'EN_COLA'
    Verificar 'INICIAR' (Decidir $dj $idSesion $idP2 'INICIAR' $null).Json.estado 'REPRODUCIENDOSE'
    VerificarCodigo 'OMITIR exige motivo' (Decidir $dj $idSesion $idP2 'OMITIR' $null) 400 'motivo_requerido'
    Verificar 'OMITIR con motivo' (Decidir $dj $idSesion $idP2 'OMITIR' 'Fallo el audio').Json.estado 'OMITIDA'

    VerificarCodigo 'transicion invalida' (Decidir $dj $idSesion $idP1 'INICIAR' $null) 409 'sql_51009'
    VerificarCodigo 'ENCOLAR exige APROBADA' (Decidir $dj $idSesion $idP4 'ENCOLAR' $null) 409 'sql_51009'
    VerificarCodigo 'accion desconocida' (Decidir $dj $idSesion $idP1 'BAILAR' $null) 400 'accion_invalida'
    VerificarCodigo 'asistente no decide' (Decidir $asistenteA $idSesion $idP1 'APROBAR' $null) 403 'sql_51008'
    Verificar 'RETIRAR propuesta pendiente' (Decidir $dj $idSesion $idP4 'RETIRAR' $null).Json.estado 'RETIRADA'

    Write-Host "`n== Cola y reproduccion ==" -ForegroundColor Cyan
    Verificar 'APROBAR P3' (Decidir $dj $idSesion $idP3 'APROBAR' $null).Json.estado 'APROBADA'
    Verificar 'ENCOLAR P3' (Decidir $dj $idSesion $idP3 'ENCOLAR' $null).Json.estado 'EN_COLA'
    Verificar 'INICIAR P3' (Decidir $dj $idSesion $idP3 'INICIAR' $null).Json.estado 'REPRODUCIENDOSE'

    Verificar 'ENCOLAR P1' (Decidir $dj $idSesion $idP1 'ENCOLAR' $null).Json.estado 'EN_COLA'
    VerificarCodigo 'una sola cancion en reproduccion' (Decidir $dj $idSesion $idP1 'INICIAR' $null) 409 'sql_51011'
    Verificar 'FINALIZAR P3' (Decidir $dj $idSesion $idP3 'FINALIZAR' $null).Json.estado 'REPRODUCIDA'
    Verificar 'INICIAR P1 tras finalizar' (Decidir $dj $idSesion $idP1 'INICIAR' $null).Json.estado 'REPRODUCIENDOSE'
    Verificar 'OMITIR P1' (Decidir $dj $idSesion $idP1 'OMITIR' 'Se corto la conexion').Json.estado 'OMITIDA'

    $ranking = (Api 'GET' "/api/sesiones/$idSesion/propuestas" $null $dj).Json
    Verificar 'P3 queda reproducida' (FilaRanking $ranking $idP3).estado 'REPRODUCIDA'
    Verificar 'P2 queda omitida' (FilaRanking $ranking $idP2).estado 'OMITIDA'
    Verificar 'P4 queda retirada' (FilaRanking $ranking $idP4).estado 'RETIRADA'
    Verificar 'P1 cerro su votacion' (FilaRanking $ranking $idP1).estadoVotacion 'CERRADA'
    Verificar 'empate marcado en P2 y P3' ((FilaRanking $ranking $idP2).empate) $true

    Write-Host "`n== Auditoria ==" -ForegroundColor Cyan
    $historial = @((Api 'GET' "/api/sesiones/$idSesion/decisiones" $null $dj).Json)
    Verificar 'historial con las 14 decisiones' $historial.Count 14
    $omitir = @($historial | Where-Object { $_.accion -eq 'OMITIR' })[0]
    Verificar 'historial guarda el motivo' $omitir.motivo 'Se corto la conexion'
    Verificar 'historial guarda estado anterior' $omitir.estadoAnterior 'REPRODUCIENDOSE'
    Verificar 'historial guarda estado nuevo' $omitir.estadoNuevo 'OMITIDA'
    Verificar 'historial incluye el DJ' $omitir.dj 'DJ Fase5'
    Verificar 'historial incluye la cancion' $omitir.titulo "La Tortura $marca"
    $finalizar = @($historial | Where-Object { $_.accion -eq 'FINALIZAR' })[0]
    Verificar 'FINALIZAR queda auditado' $finalizar.estadoNuevo 'REPRODUCIDA'
    VerificarCodigo 'asistente no ve historial' (Api 'GET' "/api/sesiones/$idSesion/decisiones" $null $asistenteA) 403 'sql_52021'
    VerificarCodigo 'propuesta de otra sesion' (Decidir $dj 999999 $idP3 'APROBAR' $null) 400 'propuesta_otra_sesion'
    VerificarCodigo 'sesion inexistente al listar' (Api 'GET' '/api/sesiones/999999/propuestas' $null $dj) 404 'sql_52105'

    Write-Host "`n== Pausa y cierre ==" -ForegroundColor Cyan
    Verificar 'DJ pausa la sesion' (Api 'POST' "/api/sesiones/$idSesion/pausar" $null $dj).Codigo 204
    VerificarCodigo 'no se propone en pausa' (Proponer $asistenteA $idSesion $idC6) 400 'sql_52100'
    VerificarCodigo 'no se decide en pausa' (Decidir $dj $idSesion $idP4 'APROBAR' $null) 409 'sql_51002'

    Verificar 'reabrir la sesion' (Api 'POST' "/api/sesiones/$idSesion/reanudar" $null $dj).Codigo 204
    Verificar 'cerrar sesion' (Api 'POST' "/api/sesiones/$idSesion/cerrar" $null $dj).Codigo 204

    $final = (Api 'GET' "/api/sesiones/$idSesion/propuestas" $null $dj).Json
    Verificar 'sin propuestas abiertas al cerrar' @($final.propuestas | Where-Object { $_.estado -eq 'APROBADA' -or $_.estado -eq 'EN_COLA' -or $_.estado -eq 'PENDIENTE' }).Count 0
    Verificar 'la omitida conserva su estado' (FilaRanking $final $idP2).estado 'OMITIDA'
    Verificar 'la reproducida conserva su estado' (FilaRanking $final $idP3).estado 'REPRODUCIDA'
}
finally {
    try { ConfigurarIntervalo $script:intervaloOriginal } catch { Write-Host "  aviso: no se pudo restaurar el intervalo: $($_.Exception.Message)" -ForegroundColor Yellow }
}

Write-Host "`n== Resultado ==" -ForegroundColor Cyan
if ($script:fallos -eq 0) {
    Write-Host "  Todas las verificaciones pasaron." -ForegroundColor Green
    exit 0
}

Write-Host "  $($script:fallos) verificacion(es) fallaron." -ForegroundColor Red
exit 1
