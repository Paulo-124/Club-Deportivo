package com.club.deportivo.ui.usuarios;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentFormularioUsuarioBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Rol;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.ui.personas.PersonaAdapter;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.PasswordUtils;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

/** Alta y edición de usuarios (solo administrador), incluido el restablecimiento de contraseña. */
public class FormularioUsuarioFragment extends Fragment {
    private FragmentFormularioUsuarioBinding b;
    private UsuarioDao usuarioDao;
    private PersonaDao personaDao;
    private SessionManager sesion;
    private PersonaAdapter adapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable busquedaPendiente;

    private long usuarioId;
    private Usuario original;           // null si es nuevo
    private Persona elegida;            // persona vinculada (null = cuenta técnica o sin elegir)
    private long incluirId = 0L;        // al editar: la persona del propio usuario también debe aparecer
    private boolean guardando;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentFormularioUsuarioBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        usuarioDao = new UsuarioDao(requireContext());
        personaDao = new PersonaDao(requireContext());
        sesion = new SessionManager(requireContext());
        usuarioId = requireArguments().getLong("usuarioId", 0L);
        long personaPrefijada = requireArguments().getLong("personaId", 0L);

        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        b.btnGuardar.setOnClickListener(v -> guardar());
        b.chipsRol.check(R.id.rolJugador);

        b.etPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                b.pbFuerza.setProgress(PasswordUtils.fuerza(s.toString()));
            }
        });

        adapter = new PersonaAdapter(this::elegirPersona);
        b.rvPersonasSinUsuario.setAdapter(adapter);
        b.chipSinPersona.setOnCheckedChangeListener((c, marcado) -> {
            if (marcado) {                      // "cuenta técnica": desmarca la persona elegida
                elegida = null;
                adapter.setSeleccionado(-1);
                b.tilBuscarPersona.setError(null);
            }
        });
        b.etBuscarPersona.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                if (busquedaPendiente != null) handler.removeCallbacks(busquedaPendiente);
                busquedaPendiente = () -> buscarPersonas();
                handler.postDelayed(busquedaPendiente, 300);
            }
        });

        if (usuarioId != 0L) {
            b.toolbar.setTitle(R.string.usuario_titulo_editar);
            b.tilPassword.setHint(getString(R.string.hint_pass_nueva_opcional));
            b.tilPassword.setHelperText(getString(R.string.helper_pass_editar));
            if (state == null) cargarParaEditar(); else buscarPersonas();
        } else {
            if (personaPrefijada != 0L && state == null) prefijarPersona(personaPrefijada);
            else buscarPersonas();
        }
    }

    // ------------------------------------------------------------------ carga

    private void cargarParaEditar() {
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    Usuario u = usuarioDao.obtener(usuarioId);
                    Persona p = (u != null && u.personaId != null) ? personaDao.obtener(u.personaId) : null;
                    return new Object[]{u, p};
                },
                r -> {
                    original = (Usuario) r[0];
                    if (original == null) { NavHostFragment.findNavController(this).popBackStack(); return; }
                    elegida = (Persona) r[1];
                    incluirId = original.personaId == null ? 0L : original.personaId;

                    b.etEmail.setText(original.email);
                    b.swActivo.setChecked(original.activo);
                    b.chipsRol.check(idChip(original.rol));
                    if (elegida == null) b.chipSinPersona.setChecked(true);

                    if (original.id == sesion.getUsuarioId()) {        // su propia cuenta
                        for (int i = 0; i < b.chipsRol.getChildCount(); i++) b.chipsRol.getChildAt(i).setEnabled(false);
                        b.swActivo.setEnabled(false);
                        Snackbar.make(b.getRoot(), R.string.aviso_propia_cuenta, Snackbar.LENGTH_LONG).show();
                    }
                    buscarPersonas();
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    /** Llegó desde "Crear acceso" en el detalle de una persona. */
    private void prefijarPersona(long personaId) {
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> personaDao.obtener(personaId),
                p -> {
                    if (p != null) {
                        elegida = p;
                        b.chipsRol.check(p.esJugador ? R.id.rolJugador : R.id.rolDelegado);
                    }
                    buscarPersonas();
                },
                e -> buscarPersonas());
    }

    private void buscarPersonas() {
        if (b == null) return;
        final String texto = b.etBuscarPersona.getText() == null ? "" : b.etBuscarPersona.getText().toString();
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> personaDao.listarSinUsuario(texto, incluirId),
                (List<Persona> lista) -> {
                    adapter.setDatos(lista);
                    adapter.setSeleccionado(elegida == null ? -1 : elegida.id);
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void elegirPersona(Persona p) {
        elegida = p;
        adapter.setSeleccionado(p.id);
        b.chipSinPersona.setChecked(false);
        b.tilBuscarPersona.setError(null);
    }

    // ---------------------------------------------------------------- guardar

    private void guardar() {
        if (guardando) return;
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);
        b.tilBuscarPersona.setError(null);

        String email = textoDe(b.etEmail);
        String clave = b.etPassword.getText() == null ? "" : b.etPassword.getText().toString();
        boolean esNuevo = usuarioId == 0L;
        boolean ok = true;

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError(getString(R.string.error_email_formato));
            ok = false;
        }
        // Nuevo: la contraseña inicial es obligatoria. Editando: vacía = no cambia.
        if ((esNuevo || !clave.isEmpty()) && !PasswordUtils.esValida(clave)) {
            b.tilPassword.setError(getString(R.string.error_pass_formato));
            ok = false;
        }

        Rol rol = rolElegido();
        boolean propia = original != null && original.id == sesion.getUsuarioId();
        if (propia) rol = original.rol;                                 // no puede cambiar su propio rol

        if (elegida == null && !b.chipSinPersona.isChecked()) {
            b.tilBuscarPersona.setError(getString(R.string.error_persona_requerida));
            ok = false;
        } else if (elegida == null && rol != Rol.ADMIN) {               // cuenta técnica => solo ADMIN
            b.tilBuscarPersona.setError(getString(R.string.error_tecnica_admin));
            ok = false;
        } else if (elegida != null && rol == Rol.JUGADOR && !elegida.esJugador) {
            b.tilBuscarPersona.setError(getString(R.string.error_no_jugador));
            ok = false;
        } else if (elegida != null && rol == Rol.DELEGADO && !elegida.esDelegado) {
            b.tilBuscarPersona.setError(getString(R.string.error_no_delegado));
            ok = false;
        }
        if (!ok) return;

        Usuario u = new Usuario();
        u.id = usuarioId;
        u.email = email;
        u.rol = rol;
        u.activo = propia || b.swActivo.isChecked();                    // no puede desactivarse a sí mismo
        u.personaId = elegida == null ? null : elegida.id;

        final String claveNueva = clave.isEmpty() ? null : clave;
        guardando = true;
        b.btnGuardar.setEnabled(false);
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    if (usuarioDao.existeEmail(u.email, u.id)) return false;   // correo repetido
                    if (u.id == 0L) usuarioDao.insertar(u, claveNueva);
                    else usuarioDao.actualizar(u, claveNueva);
                    return true;
                },
                guardado -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    if (!guardado) {
                        b.tilEmail.setError(getString(R.string.error_email_repetido));
                        return;
                    }
                    Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.usuario_guardado, Snackbar.LENGTH_SHORT).show();
                    NavHostFragment.findNavController(this).popBackStack();
                },
                e -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show();
                });
    }

    private Rol rolElegido() {
        int id = b.chipsRol.getCheckedChipId();
        if (id == R.id.rolAdmin) return Rol.ADMIN;
        if (id == R.id.rolDelegado) return Rol.DELEGADO;
        return Rol.JUGADOR;
    }

    private static int idChip(Rol r) {
        switch (r) {
            case ADMIN: return R.id.rolAdmin;
            case DELEGADO: return R.id.rolDelegado;
            default: return R.id.rolJugador;
        }
    }

    private static String textoDe(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        b = null;
    }
}
