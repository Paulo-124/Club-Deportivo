package com.club.deportivo.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.club.deportivo.R;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.ActivityCambiarClaveBinding;
import com.club.deportivo.ui.main.MainActivity;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.PasswordUtils;
import com.club.deportivo.util.SessionManager;

/** Cambio de contraseña: obligatorio tras el primer ingreso o un restablecimiento, y voluntario desde el perfil. */
public class CambiarClaveActivity extends AppCompatActivity {
    public static final String EXTRA_FORZADO = "forzado";

    private ActivityCambiarClaveBinding b;
    private SessionManager sesion;
    private UsuarioDao usuarioDao;
    private boolean forzado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityCambiarClaveBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        sesion = new SessionManager(this);
        usuarioDao = new UsuarioDao(this);
        forzado = getIntent().getBooleanExtra(EXTRA_FORZADO, false);
        b.tvAviso.setVisibility(forzado ? View.VISIBLE : View.GONE);

        b.etNueva.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                b.pbFuerza.setProgress(PasswordUtils.fuerza(s.toString()));
            }
        });
        b.btnCambiar.setOnClickListener(v -> cambiar());

        // Si el cambio es obligatorio, "atrás" cierra la sesión en lugar de saltarse el cambio.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (forzado) {
                    sesion.cerrar();
                    startActivity(new Intent(CambiarClaveActivity.this, LoginActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }
                finish();
            }
        });
    }

    private void cambiar() {
        b.tilActual.setError(null);
        b.tilNueva.setError(null);
        b.tilRepetir.setError(null);
        String actual = texto(b.etActual.getText());
        String nueva = texto(b.etNueva.getText());
        String repetir = texto(b.etRepetir.getText());

        boolean valido = true;
        if (actual.isEmpty()) { b.tilActual.setError(getString(R.string.campo_obligatorio)); valido = false; }
        if (!PasswordUtils.esValida(nueva)) { b.tilNueva.setError(getString(R.string.error_pass_formato)); valido = false; }
        else if (nueva.equals(actual)) { b.tilNueva.setError(getString(R.string.error_pass_igual)); valido = false; }
        if (!nueva.equals(repetir)) { b.tilRepetir.setError(getString(R.string.error_pass_no_coincide)); valido = false; }
        if (!valido) return;

        cargando(true);
        AppExecutors.ejecutar(this,
                () -> usuarioDao.cambiarClave(sesion.getUsuarioId(), actual, nueva),
                ok -> {
                    cargando(false);
                    if (!ok) {
                        b.tilActual.setError(getString(R.string.error_pass_actual));
                        return;
                    }
                    sesion.marcarClaveCambiada();
                    Toast.makeText(this, R.string.clave_actualizada, Toast.LENGTH_SHORT).show();
                    if (forzado) {
                        startActivity(new Intent(this, MainActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                    }
                    finish();
                },
                e -> {
                    cargando(false);
                    Toast.makeText(this, R.string.error_generico, Toast.LENGTH_LONG).show();
                });
    }

    private void cargando(boolean si) {
        b.progress.setVisibility(si ? View.VISIBLE : View.GONE);
        b.btnCambiar.setText(si ? "" : getString(R.string.btn_cambiar_clave));
        b.btnCambiar.setEnabled(!si);
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }
}
