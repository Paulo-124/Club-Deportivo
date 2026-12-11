package com.club.deportivo.ui.personas;

import android.database.sqlite.SQLiteConstraintException;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.databinding.FragmentFormularioPersonaBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** Alta y edición de personas. Las validaciones corren en pantalla; el guardado, en segundo plano. */
public class FormularioPersonaFragment extends Fragment {
    private static final DateTimeFormatter VISTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private FragmentFormularioPersonaBinding b;
    private PersonaDao dao;
    private SessionManager sesion;
    private long personaId;
    private Persona original;          // null si es una persona nueva
    private LocalDate fecha;
    private Bitmap fotoPendiente;
    private boolean guardando;

    private final ActivityResultLauncher<String> galeria =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::alElegirDeGaleria);
    private final ActivityResultLauncher<Void> camara =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), this::alTomarFoto);

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentFormularioPersonaBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new PersonaDao(requireContext());
        sesion = new SessionManager(requireContext());
        personaId = requireArguments().getLong("personaId", 0L);

        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        b.chipsPosicion.check(R.id.posPortero);

        b.cbJugador.setOnCheckedChangeListener((c, marcado) -> b.groupJugador.setVisibility(marcado ? View.VISIBLE : View.GONE));
        b.cbDelegado.setOnCheckedChangeListener((c, marcado) -> b.groupDelegado.setVisibility(marcado ? View.VISIBLE : View.GONE));
        b.etFecha.setOnClickListener(v -> elegirFecha());
        b.btnFoto.setOnClickListener(v -> elegirOrigenFoto());
        b.btnGuardar.setOnClickListener(v -> guardar());

        aplicarPermisosDelRol();
        if (personaId != 0L) {
            b.toolbar.setTitle(R.string.menu_editar);
            if (state == null) cargarParaEditar();
        }
    }

    /** El delegado solo registra jugadores: "Es jugador" marcado y bloqueado, "Es delegado" bloqueado. */
    private void aplicarPermisosDelRol() {
        if (!sesion.esAdmin()) {
            b.cbJugador.setChecked(true);
            b.cbJugador.setEnabled(false);
            b.cbDelegado.setChecked(false);
            b.cbDelegado.setEnabled(false);
            b.swActivo.setVisibility(View.GONE);
            b.cbCrearAcceso.setVisibility(View.GONE);
        }
    }

    private void cargarParaEditar() {
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> dao.obtener(personaId),
                p -> {
                    if (p == null) { NavHostFragment.findNavController(this).popBackStack(); return; }
                    original = p;
                    b.etDni.setText(p.dni);
                    b.etNombre.setText(p.nombre);
                    b.etApellidos.setText(p.apellidos);
                    ponerFecha(LocalDate.parse(p.fechaNacimiento));
                    b.swActivo.setChecked(p.activo);
                    b.cbJugador.setChecked(p.esJugador);
                    b.cbDelegado.setChecked(p.esDelegado);
                    if (p.posicion != null) b.chipsPosicion.check(idChip(p.posicion));
                    b.etTelefono.setText(p.telefono);
                    b.etCorreo.setText(p.correo);
                    b.cbConsentimiento.setChecked(p.consentimientoAdulto);
                    FotoUtils.mostrar(b.ivFoto, p.foto);
                    if (p.tieneAcceso) b.cbCrearAcceso.setVisibility(View.GONE);   // ya tiene usuario
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    // ------------------------------------------------------------ fecha / menor

    private void elegirFecha() {
        long inicial = (fecha != null ? fecha : LocalDate.now().minusYears(18))
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli();

        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setEnd(MaterialDatePicker.todayInUtcMilliseconds())
                .build();

        MaterialDatePicker<Long> picker =
                MaterialDatePicker.Builder.datePicker()
                        .setTitleText(R.string.hint_fecha)
                        .setSelection(inicial)
                        .setCalendarConstraints(constraints)
                        .build();

        picker.addOnPositiveButtonClickListener(sel ->
                ponerFecha(
                        Instant.ofEpochMilli(sel)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                )
        );

        picker.show(getChildFragmentManager(), "fecha");
    }

    private void ponerFecha(LocalDate f) {
        fecha = f;
        b.etFecha.setText(f.format(VISTA));
        b.tilFecha.setError(null);
        boolean menor = f.isAfter(LocalDate.now().minusYears(18));
        b.tvAvisoMenor.setVisibility(menor ? View.VISIBLE : View.GONE);
        b.cbConsentimiento.setVisibility(menor ? View.VISIBLE : View.GONE);
    }

    // -------------------------------------------------------------------- foto

    private void elegirOrigenFoto() {
        String[] opciones = {getString(R.string.foto_camara), getString(R.string.foto_galeria)};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.foto_origen_titulo)
                .setItems(opciones, (d, cual) -> {
                    if (cual == 0) camara.launch(null); else galeria.launch("image/*");
                })
                .show();
    }

    private void alElegirDeGaleria(@Nullable Uri uri) {
        if (uri == null) return;
        final android.content.Context app = requireContext().getApplicationContext();
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> FotoUtils.decodificar(app, uri),
                this::alTomarFoto,
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void alTomarFoto(@Nullable Bitmap bmp) {
        if (bmp == null) return;
        fotoPendiente = bmp;                        // se guarda en disco junto con la persona
        b.ivFoto.setImageBitmap(bmp);
    }

    // ----------------------------------------------------------------- guardar

    private void guardar() {
        if (guardando) return;
        Persona p = leerYValidar();
        if (p == null) return;

        guardando = true;
        b.btnGuardar.setEnabled(false);
        final boolean crearAcceso = b.cbCrearAcceso.getVisibility() == View.VISIBLE && b.cbCrearAcceso.isChecked();
        final Bitmap foto = fotoPendiente;
        final String fotoAnterior = p.foto;
        final boolean cambioEstado = original != null && original.activo != p.activo;
        final android.content.Context app = requireContext().getApplicationContext();

        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    // Un delegado que representa a un equipo no puede dejar de ser delegado.
                    if (original != null && original.esDelegado && !p.esDelegado && dao.tieneEquipo(original.dni)) return -2L;
                    if (dao.existeDni(p.dni, p.id)) return -1L;   // la pantalla mostrará "DNI repetido"
                    long id;
                    if (p.id == 0) {
                        id = dao.insertar(p);                     // persona nueva
                    } else {
                        dao.actualizar(p);                        // edición
                        id = p.id;
                        // Si el administrador cambió "Activo", también se ajusta el usuario (transacción).
                        if (cambioEstado) dao.cambiarEstado(id, p.activo);
                    }
                    if (foto != null) {
                        dao.actualizarFoto(id, FotoUtils.guardar(app, id, foto, fotoAnterior));
                    }
                    return id;
                },
                id -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    if (id == -1L) {
                        b.tilDni.setError(getString(R.string.error_dni_repetido));
                        return;
                    }
                    if (id == -2L) {
                        Snackbar.make(b.getRoot(), R.string.error_delegado_con_equipo, Snackbar.LENGTH_LONG).show();
                        return;
                    }
                    Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.persona_guardada, Snackbar.LENGTH_SHORT).show();
                    NavController nav = NavHostFragment.findNavController(this);
                    if (crearAcceso) {
                        Bundle args = new Bundle();
                        args.putLong("personaId", id);
                        nav.navigate(R.id.formularioUsuarioFragment, args,
                                new NavOptions.Builder().setPopUpTo(R.id.formularioPersonaFragment, true).build());
                    } else {
                        nav.popBackStack();
                    }
                },
                e -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    int mensaje = e instanceof SQLiteConstraintException ? R.string.error_duplicado : R.string.error_generico;
                    Snackbar.make(b.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
                });
    }

    /** Valida los campos y arma la persona; devuelve null (y marca el error) si algo falla. */
    @Nullable
    private Persona leerYValidar() {
        b.tilDni.setError(null);
        b.tilNombre.setError(null);
        b.tilApellidos.setError(null);
        b.tilFecha.setError(null);
        b.tilTelefono.setError(null);
        b.tilCorreo.setError(null);
        b.cbConsentimiento.setError(null);

        String dni = texto(b.etDni);
        String nombre = texto(b.etNombre);
        String apellidos = texto(b.etApellidos);
        boolean jugador = b.cbJugador.isChecked();
        boolean delegado = b.cbDelegado.isChecked();
        boolean ok = true;

        if (!dni.matches("\\d{8}")) { b.tilDni.setError(getString(R.string.error_dni_formato)); ok = false; }
        if (nombre.isEmpty()) { b.tilNombre.setError(getString(R.string.campo_obligatorio)); ok = false; }
        if (apellidos.isEmpty()) { b.tilApellidos.setError(getString(R.string.campo_obligatorio)); ok = false; }
        if (fecha == null) { b.tilFecha.setError(getString(R.string.campo_obligatorio)); ok = false; }
        if (!jugador && !delegado) {
            Snackbar.make(b.getRoot(), R.string.error_tipo, Snackbar.LENGTH_LONG).show();
            ok = false;
        }
        String telefono = texto(b.etTelefono);
        String correo = texto(b.etCorreo);
        if (delegado) {
            if (!telefono.matches("\\d{9}")) { b.tilTelefono.setError(getString(R.string.error_telefono)); ok = false; }
            if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) { b.tilCorreo.setError(getString(R.string.error_correo)); ok = false; }
        }
        boolean menor = fecha != null && fecha.isAfter(LocalDate.now().minusYears(18));
        if (menor && !b.cbConsentimiento.isChecked()) {
            b.cbConsentimiento.setError(getString(R.string.error_consentimiento));
            ok = false;
        }
        if (!ok) return null;

        Persona p = new Persona();
        p.id = personaId;
        p.dni = dni;
        p.nombre = nombre;
        p.apellidos = apellidos;
        p.fechaNacimiento = fecha.toString();                 // ISO yyyy-MM-dd
        p.activo = sesion.esAdmin() ? b.swActivo.isChecked() : (original == null || original.activo);
        p.esJugador = jugador;
        p.esDelegado = delegado;
        p.posicion = jugador ? posicionElegida() : null;
        p.telefono = delegado ? telefono : null;
        p.correo = delegado ? correo : null;
        p.consentimientoAdulto = menor && b.cbConsentimiento.isChecked();
        if (original != null) {                               // lo que no se edita aquí se conserva
            p.foto = original.foto;
            p.numeroCamiseta = original.numeroCamiseta;
        }
        return p;
    }

    private Posicion posicionElegida() {
        int id = b.chipsPosicion.getCheckedChipId();
        if (id == R.id.posDefensa) return Posicion.DEFENSA;
        if (id == R.id.posMedio) return Posicion.MEDIOCAMPISTA;
        if (id == R.id.posDelantero) return Posicion.DELANTERO;
        return Posicion.PORTERO;
    }

    private static int idChip(Posicion p) {
        switch (p) {
            case DEFENSA: return R.id.posDefensa;
            case MEDIOCAMPISTA: return R.id.posMedio;
            case DELANTERO: return R.id.posDelantero;
            default: return R.id.posPortero;
        }
    }

    private static String texto(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
