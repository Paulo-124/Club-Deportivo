package com.club.deportivo.model;

public class ResultadoAuth {
    public enum Resultado { OK, CREDENCIALES_INCORRECTAS, CUENTA_INACTIVA }

    public final Resultado resultado;
    public final Usuario usuario;

    private ResultadoAuth(Resultado resultado, Usuario usuario) {
        this.resultado = resultado;
        this.usuario = usuario;
    }

    public static ResultadoAuth ok(Usuario u) { return new ResultadoAuth(Resultado.OK, u); }
    public static ResultadoAuth credencialesIncorrectas() { return new ResultadoAuth(Resultado.CREDENCIALES_INCORRECTAS, null); }
    public static ResultadoAuth cuentaInactiva() { return new ResultadoAuth(Resultado.CUENTA_INACTIVA, null); }
}
