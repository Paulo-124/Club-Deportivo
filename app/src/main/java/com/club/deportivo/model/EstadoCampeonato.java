package com.club.deportivo.model;

import androidx.annotation.StringRes;
import com.club.deportivo.R;

public enum EstadoCampeonato {
    PROGRAMADO(R.string.camp_programado),
    EN_CURSO(R.string.camp_en_curso),
    FINALIZADO(R.string.camp_finalizado);

    @StringRes public final int etiqueta;

    EstadoCampeonato(@StringRes int etiqueta) {
        this.etiqueta = etiqueta;
    }
}
