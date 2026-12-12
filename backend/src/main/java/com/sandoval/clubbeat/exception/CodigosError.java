package com.sandoval.clubbeat.exception;

/**
 * Códigos estables del contrato ClubBeat. Los que empiezan por {@code sql_}
 * conservan el número del THROW del legado para no romper comparaciones.
 */
public final class CodigosError {

    public static final String DATOS_INVALIDOS = "datos_invalidos";
    public static final String CODIGO_REQUERIDO = "codigo_requerido";
    public static final String ROL_INVALIDO = "sql_52010";
    public static final String USUARIO_INEXISTENTE = "sql_52011";
    public static final String SALA_INEXISTENTE = "sql_52020";
    public static final String SESION_INEXISTENTE = "sql_52020";
    public static final String SIN_PERMISO = "sql_52021";
    public static final String SALA_INACTIVA = "sql_52022";
    public static final String TRANSICION_INVALIDA = "sql_52022";
    public static final String CODIGO_INVALIDO = "sql_52023";
    public static final String SESION_NO_ACTIVA = "sql_52024";
    public static final String PARTICIPANTE_BLOQUEADO = "sql_52025";
    public static final String SALA_OCUPADA = "sql_52026";
    public static final String NO_ES_DJ = "sql_52027";
    public static final String PARTICIPACION_INEXISTENTE = "sql_52028";
    public static final String SESION_INVALIDA = "sql_52029";
    public static final String DJ_NO_ASIGNADO = "sql_52030";
    public static final String DJ_SIN_SALAS = "sql_52031";
    public static final String SALA_AJENA = "sql_52032";
    public static final String SALA_DUPLICADA = "sql_52033";
    public static final String SALA_INVALIDA = "sql_52034";

    // Fase 5 — canciones, propuestas, votos, decisiones y cola.
    public static final String SESION_NO_ACTIVA_PROPUESTA = "sql_52100";
    public static final String CANCION_YA_PROPUESTA = "sql_52101";
    public static final String LIMITE_PROPUESTAS = "sql_52102";
    public static final String INTERVALO_PROPUESTAS = "sql_52103";
    public static final String CANCION_NO_DISPONIBLE = "sql_52104";
    public static final String PROPUESTA_INEXISTENTE = "sql_52105";
    public static final String SIN_PARTICIPACION = "sql_52106";
    public static final String CANCION_INVALIDA = "cancion_requerida";
    public static final String CANCION_DATOS_INVALIDOS = "sql_52120";
    public static final String SESION_NO_ACTIVA_DECISION = "sql_51002";
    public static final String VOTANTE_SIN_PARTICIPACION = "sql_51003";
    public static final String CANCION_RETIRADA = "sql_51004";
    public static final String VOTO_NO_PERMITIDO = "sql_51006";
    public static final String VOTO_DUPLICADO = "sql_51007";
    public static final String NO_ES_DJ_RESPONSABLE = "sql_51008";
    public static final String TRANSICION_NO_PERMITIDA = "sql_51009";
    public static final String MOTIVO_REQUERIDO = "motivo_requerido";
    public static final String YA_HAY_REPRODUCCION = "sql_51011";
    public static final String COLA_NO_DISPONIBLE = "sql_51012";
    public static final String ACCION_INVALIDA = "accion_invalida";
    public static final String PROPUESTA_OTRA_SESION = "propuesta_otra_sesion";

    // Fase 6 — desempate, cierre automático y tiempo real.
    public static final String DESEMPATE_YA_ABIERTO = "sql_52107";
    public static final String DESEMPATE_CERRADO = "sql_52108";
    public static final String DESEMPATE_VOTO_DUPLICADO = "sql_52109";
    public static final String DESEMPATE_CANDIDATA_INVALIDA = "sql_52110";
    public static final String DESEMPATE_SIN_EMPATE = "sql_52111";
    public static final String DESEMPATE_SESION_INEXISTENTE = "sql_52105";
    public static final String DESEMPATE_OTRA_SESION = "desempate_otra_sesion";

    private CodigosError() {
    }
}
