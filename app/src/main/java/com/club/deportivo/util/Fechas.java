package com.club.deportivo.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class Fechas {
    private static final DateTimeFormatter VISTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Fechas() { }

    /** yyyy-MM-dd (como se guarda en SQLite) -> dd/MM/yyyy (como se muestra). */
    public static String vista(String iso) {
        if (iso == null || iso.length() < 10) return "";
        return LocalDate.parse(iso.substring(0, 10)).format(VISTA);
    }
}
