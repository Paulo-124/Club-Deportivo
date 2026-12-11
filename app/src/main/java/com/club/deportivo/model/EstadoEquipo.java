package com.club.deportivo.model;

import androidx.annotation.StringRes;
import com.club.deportivo.R;

public enum EstadoEquipo {
    ACTIVO(R.string.estado_activo),
    INACTIVO(R.string.estado_inactivo);

    @StringRes public final int etiqueta;

    EstadoEquipo(@StringRes int etiqueta) {
        this.etiqueta = etiqueta;
    }
}
