package com.club.deportivo.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.club.deportivo.R;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.ActivityLoginBinding;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.ui.main.MainActivity;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.SessionManager;

public class LoginActivity extends AppCompatActivity {

    /** Ejercicio G2-1: 3 intentos fallidos seguidos bloquean el botón 30 segundos. */
    private static final int MAX_INTENTOS = 3;
    private static final long BLOQUEO_MS = 30_000L;
    private static int intentosFallidos = 0;
    private static long bloqueadoHasta = 0L;

    private ActivityLoginBinding b;
    private UsuarioDao usuarioDao;
    private SessionManager sesion;
    private final android.os.Handler reloj = new android.os.Handler(android.os.Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sesion = new SessionManager(this);
        if (sesion.estaActiva()) {                 // la sesión se guardó: entra directo, sin pedir login
            abrirSiguientePantalla();
            return;
        }
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        usuarioDao = new UsuarioDao(this);

        b.btnIngresar.setOnClickListener(v -> ingresar());
        b.etPassword.setOnEditorActionListener((v, accion, ev) -> {
            if (accion == EditorInfo.IME_ACTION_DONE) { ingresar(); return true; }
            return false;
        });
        b.btnOlvide.setOnClickListener(v -> Toast.makeText(this, R.string.olvide_aviso, Toast.LENGTH_LONG).show());
    }

    @Override
    protected void onDestroy() {
        reloj.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void ingresar() {
        ocultarError();
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);

        String email = textoDe(b.etEmail);
        String clave = b.etPassword.getText() == null ? "" : b.etPassword.getText().toString();
        boolean valido = true;
        if (email.isEmpty()) { b.tilEmail.setError(getString(R.string.campo_obligatorio)); valido = false; }
        if (clave.isEmpty()) { b.tilPassword.setError(getString(R.string.campo_obligatorio)); valido = false; }
        if (!valido) return;

        long restante = bloqueadoHasta - System.currentTimeMillis();
        if (restante > 0) {
            mostrarBloqueo(restante);
            return;
        }

        cargando(true);
        AppExecutors.ejecutar(this,
                () -> usuarioDao.autenticar(email, clave),      // 1. hilo de fondo
                r -> {                                          // 2. hilo principal
                    cargando(false);
                    switch (r.resultado) {
                        case OK:
                            intentosFallidos = 0;
                            alIngresar(r.usuario);
                            break;
                        case CUENTA_INACTIVA:
                            mostrarError(getString(R.string.error_cuenta_inactiva));
                            break;
                        default:                                // credenciales incorrectas
                            intentosFallidos++;
                            if (intentosFallidos >= MAX_INTENTOS) {
                                intentosFallidos = 0;
                                bloqueadoHasta = System.currentTimeMillis() + BLOQUEO_MS;
                                mostrarBloqueo(BLOQUEO_MS);
                            } else {
                                mostrarError(getString(R.string.error_credenciales));
                            }
                    }
                },
                e -> {                                          // 3. si hubo una excepción
                    cargando(false);
                    mostrarError(getString(R.string.error_generico));
                });
    }

    /** Guarda la sesión y abre el cambio de contraseña o la pantalla principal. */
    private void alIngresar(Usuario u) {
        sesion.iniciar(u);
        abrirSiguientePantalla();
    }

    private void abrirSiguientePantalla() {
        Intent i = sesion.debeCambiarClave()
                ? new Intent(this, CambiarClaveActivity.class).putExtra(CambiarClaveActivity.EXTRA_FORZADO, true)
                : new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private void mostrarBloqueo(long restanteMs) {
        long seg = (restanteMs + 999) / 1000;
        mostrarError(getString(R.string.error_bloqueo, (int) seg));
        b.btnIngresar.setEnabled(false);
        reloj.postDelayed(() -> {
            long falta = bloqueadoHasta - System.currentTimeMillis();
            if (falta > 0) {
                mostrarBloqueo(falta);
            } else {
                b.btnIngresar.setEnabled(true);
                ocultarError();
            }
        }, 1000);
    }

    private void cargando(boolean si) {
        b.progress.setVisibility(si ? View.VISIBLE : View.GONE);
        b.btnIngresar.setText(si ? "" : getString(R.string.btn_ingresar));
        b.btnIngresar.setEnabled(!si);
    }

    private void mostrarError(String mensaje) {
        b.tvError.setText(mensaje);
        b.cardError.setVisibility(View.VISIBLE);
    }

    private void ocultarError() {
        b.cardError.setVisibility(View.GONE);
    }

    private static String textoDe(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
