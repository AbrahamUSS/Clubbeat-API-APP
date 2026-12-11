package com.sandoval.clubbeat.exception;

/**
 * Códigos estables del contrato ClubBeat. Los que empiezan por {@code sql_}
 * conservan el número del THROW del legado para no romper comparaciones.
 */
public final class CodigosError {

    public static final String DATOS_INVALIDOS = "datos_invalidos";
    public static final String ROL_INVALIDO = "sql_52010";
    public static final String USUARIO_INEXISTENTE = "sql_52011";
    public static final String SALA_INEXISTENTE = "sql_52020";
    public static final String SIN_PERMISO = "sql_52021";
    public static final String SALA_INACTIVA = "sql_52022";
    public static final String NO_ES_DJ = "sql_52027";
    public static final String DJ_NO_ASIGNADO = "sql_52030";
    public static final String DJ_SIN_SALAS = "sql_52031";
    public static final String SALA_AJENA = "sql_52032";
    public static final String SALA_DUPLICADA = "sql_52033";
    public static final String SALA_INVALIDA = "sql_52034";

    private CodigosError() {
    }
}
