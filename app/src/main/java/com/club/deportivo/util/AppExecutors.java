package com.club.deportivo.util;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Ejecuta el trabajo con la base de datos en un hilo de fondo y entrega el resultado en el hilo principal.
 * Si la pantalla ya se destruyó, no entrega nada (evita errores al girar o cerrar).
 */
public final class AppExecutors {
    private static final String TAG = "AppExecutors";
    private static final ExecutorService FONDO = Executors.newFixedThreadPool(2);
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private AppExecutors() { }

    public static <T> void ejecutar(LifecycleOwner dueno, Callable<T> trabajo,
                                    Consumer<T> alTerminar, Consumer<Throwable> alFallar) {
        FONDO.execute(() -> {
            T resultado = null;
            Throwable error = null;
            try {
                resultado = trabajo.call();
            } catch (Throwable t) {
                Log.e(TAG, "Falló la tarea en segundo plano", t);
                error = t;
            }
            final T r = resultado;
            final Throwable e = error;
            PRINCIPAL.post(() -> {
                if (dueno.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) return;
                if (e != null) alFallar.accept(e); else alTerminar.accept(r);
            });
        });
    }
}
