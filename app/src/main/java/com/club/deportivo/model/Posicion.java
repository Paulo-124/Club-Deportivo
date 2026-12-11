package com.club.deportivo.model;

import androidx.annotation.StringRes;
import com.club.deportivo.R;

public enum Posicion {
    PORTERO(R.string.pos_portero),
    DEFENSA(R.string.pos_defensa),
    MEDIOCAMPISTA(R.string.pos_medio),
    DELANTERO(R.string.pos_delantero);

    @StringRes public final int etiqueta;

    Posicion(@StringRes int etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** Devuelve null si el texto es null (los delegados no tienen posición). */
    public static Posicion desde(String texto) {
        return texto == null ? null : valueOf(texto);
    }
}
