package com.club.deportivo.ui.equipos;

import android.database.sqlite.SQLiteConstraintException;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.EquipoDao;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.databinding.FragmentFormularioEquipoBinding;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.Persona;
import com.club.deportivo.ui.personas.PersonaAdapter;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

/**
 * Alta y edición de equipos. El administrador elige al delegado entre los que aún no tienen equipo;
 * un delegado solo registra o edita su propio equipo (su DNI se toma de su sesión).
 */
public class FormularioEquipoFragment extends Fragment {
    private FragmentFormularioEquipoBinding b;
    private EquipoDao equipoDao;
    private PersonaDao personaDao;
    private SessionManager sesion;
    private PersonaAdapter adapter;

    private long equipoId;
    private Equipo original;
    private Persona elegida;            // admin: delegado seleccionado en la lista
    private String dniPropio;           // delegado: su propio DNI
    private Bitmap logoPendiente;
    private boolean guardando;

    private final ActivityResultLauncher<String> galeria =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::alElegirLogo);

    private static class Datos {
        Equipo equipo;
        List<Persona> delegados;
        Persona propia;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentFormularioEquipoBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        equipoDao = new EquipoDao(requireContext());
        personaDao = new PersonaDao(requireContext());
        sesion = new SessionManager(requireContext());
        equipoId = requireArguments().getLong("equipoId", 0L);

        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        b.btnLogo.setOnClickListener(v -> galeria.launch("image/*"));
        b.btnGuardar.setOnClickListener(v -> guardar());

        adapter = new PersonaAdapter(p -> {
            elegida = p;
            adapter.setSeleccionado(p.id);
            b.tvErrorDelegado.setVisibility(View.GONE);
        });
        b.rvDelegados.setAdapter(adapter);

        if (!sesion.esAdmin()) {                         // el delegado no elige delegado ni cambia el estado
            b.tvSecDelegado.setVisibility(View.GONE);
            b.rvDelegados.setVisibility(View.GONE);
            b.swActivo.setVisibility(View.GONE);
        }
        if (equipoId != 0L) b.toolbar.setTitle(R.string.equipo_titulo_editar);
        if (state == null) cargar();
    }

    private void cargar() {
        final boolean admin = sesion.esAdmin();
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    Datos d = new Datos();
                    d.equipo = equipoId != 0L ? equipoDao.obtener(equipoId) : null;
                    if (admin) d.delegados = equipoDao.delegadosDisponibles(equipoId);
                    else if (sesion.getPersonaId() != 0L) d.propia = personaDao.obtener(sesion.getPersonaId());
                    return d;
                },
                d -> {
                    boolean noPermitido = equipoId != 0L && d.equipo == null
                            || (!admin && (d.propia == null || !d.propia.esDelegado
                                || (d.equipo != null && d.equipo.delegadoPersonaId != d.propia.id)));
                    if (noPermitido) {
                        Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.error_generico, Snackbar.LENGTH_LONG).show();
                        NavHostFragment.findNavController(this).popBackStack();
                        return;
                    }
                    original = d.equipo;
                    if (original != null) {
                        b.etNombre.setText(original.nombre);
                        b.swActivo.setChecked(original.estado == EstadoEquipo.ACTIVO);
                        FotoUtils.mostrarLogo(b.ivLogo, original.logotipoUrl);
                    }
                    if (admin) {
                        adapter.setDatos(d.delegados);
                        if (original != null) {
                            for (Persona p : d.delegados) {
                                if (p.dni.equals(original.dniDelegado)) elegida = p;
                            }
                            if (elegida != null) adapter.setSeleccionado(elegida.id);
                        }
                    } else {
                        dniPropio = d.propia.dni;
                    }
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void alElegirLogo(@Nullable Uri uri) {
        if (uri == null) return;
        final android.content.Context app = requireContext().getApplicationContext();
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> FotoUtils.decodificar(app, uri),
                bmp -> {
                    logoPendiente = bmp;
                    b.ivLogo.setPadding(0, 0, 0, 0);
                    b.ivLogo.setImageBitmap(bmp);
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void guardar() {
        if (guardando) return;
        b.tilNombre.setError(null);
        b.tvErrorDelegado.setVisibility(View.GONE);

        String nombre = b.etNombre.getText() == null ? "" : b.etNombre.getText().toString().trim();
        boolean ok = true;
        if (nombre.length() < 2) {
            b.tilNombre.setError(getString(R.string.error_nombre_equipo));
            ok = false;
        }
        String dni = sesion.esAdmin() ? (elegida == null ? null : elegida.dni) : dniPropio;
        if (dni == null) {
            b.tvErrorDelegado.setText(R.string.error_delegado_requerido);
            b.tvErrorDelegado.setVisibility(View.VISIBLE);
            ok = false;
        }
        if (!ok) return;

        Equipo e = new Equipo();
        e.id = equipoId;
        e.dniDelegado = dni;
        e.nombre = nombre;
        e.logotipoUrl = original == null ? null : original.logotipoUrl;
        e.estado = sesion.esAdmin()
                ? (b.swActivo.isChecked() ? EstadoEquipo.ACTIVO : EstadoEquipo.INACTIVO)
                : (original == null ? EstadoEquipo.ACTIVO : original.estado);

        final Bitmap logo = logoPendiente;
        final String logoAnterior = e.logotipoUrl;
        final android.content.Context app = requireContext().getApplicationContext();
        guardando = true;
        b.btnGuardar.setEnabled(false);

        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    if (equipoDao.existeNombre(e.nombre, e.id)) return false;    // nombre repetido
                    long id = e.id == 0L ? equipoDao.insertar(e) : e.id;
                    if (e.id != 0L) equipoDao.actualizar(e);
                    if (logo != null) {
                        equipoDao.actualizarLogotipo(id, FotoUtils.guardarLogo(app, id, logo, logoAnterior));
                    }
                    return true;
                },
                guardado -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    if (!guardado) {
                        b.tilNombre.setError(getString(R.string.error_nombre_repetido));
                        return;
                    }
                    Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.equipo_guardado, Snackbar.LENGTH_SHORT).show();
                    NavHostFragment.findNavController(this).popBackStack();
                },
                err -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    int mensaje = err instanceof SQLiteConstraintException ? R.string.error_delegado_duplicado : R.string.error_generico;
                    Snackbar.make(b.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
