package com.club.deportivo.ui.campeonatos;

import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.CampeonatoDao;
import com.club.deportivo.databinding.FragmentFormularioCampeonatoBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Alta, edición y eliminación de campeonatos (solo administrador). */
public class FormularioCampeonatoFragment extends Fragment {
    private FragmentFormularioCampeonatoBinding b;
    private CampeonatoDao dao;
    private long campeonatoId;
    private Campeonato original;
    private LocalDate inicio;
    private LocalDate fin;
    private boolean guardando;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentFormularioCampeonatoBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new CampeonatoDao(requireContext());
        SessionManager sesion = new SessionManager(requireContext());
        campeonatoId = requireArguments().getLong("campeonatoId", 0L);

        if (!sesion.esAdmin()) {                         // defensa extra: solo el administrador llega aquí
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        b.etAnio.setText(String.valueOf(LocalDate.now().getYear()));
        b.etInicio.setOnClickListener(v -> elegirFecha(true));
        b.etFin.setOnClickListener(v -> elegirFecha(false));
        b.btnGuardar.setOnClickListener(v -> guardar());
        b.btnEliminar.setOnClickListener(v -> confirmarEliminar());

        if (campeonatoId != 0L) {
            b.toolbar.setTitle(R.string.campeonato_titulo_editar);
            if (state == null) cargarParaEditar();
        }
    }

    private void cargarParaEditar() {
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> dao.obtener(campeonatoId),
                c -> {
                    if (c == null) { NavHostFragment.findNavController(this).popBackStack(); return; }
                    original = c;
                    b.etDenominacion.setText(c.denominacion);
                    b.etTemporada.setText(c.temporada);
                    b.etAnio.setText(String.valueOf(c.anio));
                    ponerFecha(true, LocalDate.parse(c.fechaInicio));
                    ponerFecha(false, LocalDate.parse(c.fechaFin));
                    b.etPuntosV.setText(String.valueOf(c.puntosVictoria));
                    b.etPuntosE.setText(String.valueOf(c.puntosEmpate));
                    b.chipsEstado.check(idChip(c.estado));
                    // Eliminar solo mientras está programado (sus inscripciones se borran en cascada).
                    b.btnEliminar.setVisibility(c.estado == EstadoCampeonato.PROGRAMADO ? View.VISIBLE : View.GONE);
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void elegirFecha(boolean esInicio) {
        LocalDate base = esInicio ? inicio : fin;
        if (base == null) base = LocalDate.now();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(esInicio ? R.string.hint_fecha_inicio : R.string.hint_fecha_fin)
                .setSelection(base.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
                .build();
        picker.addOnPositiveButtonClickListener(sel ->
                ponerFecha(esInicio, Instant.ofEpochMilli(sel).atZone(ZoneOffset.UTC).toLocalDate()));
        picker.show(getChildFragmentManager(), esInicio ? "inicio" : "fin");
    }

    private void ponerFecha(boolean esInicio, LocalDate f) {
        String texto = com.club.deportivo.util.Fechas.vista(f.toString());
        if (esInicio) { inicio = f; b.etInicio.setText(texto); b.tilInicio.setError(null); }
        else { fin = f; b.etFin.setText(texto); b.tilFin.setError(null); }
    }

    private void guardar() {
        if (guardando) return;
        b.tilDenominacion.setError(null);
        b.tilTemporada.setError(null);
        b.tilAnio.setError(null);
        b.tilInicio.setError(null);
        b.tilFin.setError(null);
        b.tilPuntosV.setError(null);
        b.tilPuntosE.setError(null);

        String denominacion = texto(b.etDenominacion);
        String temporada = texto(b.etTemporada);
        Integer anio = entero(texto(b.etAnio));
        Integer pv = entero(texto(b.etPuntosV));
        Integer pe = entero(texto(b.etPuntosE));
        boolean ok = true;

        if (denominacion.isEmpty()) { b.tilDenominacion.setError(getString(R.string.campo_obligatorio)); ok = false; }
        if (temporada.isEmpty()) { b.tilTemporada.setError(getString(R.string.campo_obligatorio)); ok = false; }
        if (anio == null || anio < 2000 || anio > 2100) { b.tilAnio.setError(getString(R.string.error_anio)); ok = false; }
        if (inicio == null) { b.tilInicio.setError(getString(R.string.campo_obligatorio)); ok = false; }
        if (fin == null) { b.tilFin.setError(getString(R.string.campo_obligatorio)); ok = false; }
        else if (inicio != null && fin.isBefore(inicio)) { b.tilFin.setError(getString(R.string.error_fechas)); ok = false; }
        if (pv == null) { b.tilPuntosV.setError(getString(R.string.error_puntos)); ok = false; }
        if (pe == null) { b.tilPuntosE.setError(getString(R.string.error_puntos)); ok = false; }
        if (pv != null && pe != null && pv < pe) { b.tilPuntosV.setError(getString(R.string.error_puntos_orden)); ok = false; }
        if (!ok) return;

        Campeonato c = new Campeonato();
        c.id = campeonatoId;
        c.denominacion = denominacion;
        c.temporada = temporada;
        c.anio = anio;
        c.fechaInicio = inicio.toString();      // ISO yyyy-MM-dd
        c.fechaFin = fin.toString();
        c.puntosVictoria = pv;
        c.puntosEmpate = pe;
        c.estado = estadoElegido();

        guardando = true;
        b.btnGuardar.setEnabled(false);
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    if (dao.existe(c.denominacion, c.temporada, c.id)) return false;
                    if (c.id == 0L) dao.insertar(c); else dao.actualizar(c);
                    return true;
                },
                guardado -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    if (!guardado) {
                        b.tilDenominacion.setError(getString(R.string.error_campeonato_repetido));
                        return;
                    }
                    Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.campeonato_guardado, Snackbar.LENGTH_SHORT).show();
                    NavHostFragment.findNavController(this).popBackStack();
                },
                e -> {
                    guardando = false;
                    b.btnGuardar.setEnabled(true);
                    int mensaje = e instanceof SQLiteConstraintException ? R.string.error_campeonato_repetido : R.string.error_generico;
                    Snackbar.make(b.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
                });
    }

    private void confirmarEliminar() {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.confirmar_eliminar_campeonato)
                .setNegativeButton(R.string.btn_cancelar, null)
                .setPositiveButton(R.string.btn_eliminar, (d, w) ->
                        AppExecutors.ejecutar(getViewLifecycleOwner(),
                                () -> { dao.eliminar(campeonatoId); return true; },
                                ok -> {
                                    Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.campeonato_eliminado, Snackbar.LENGTH_SHORT).show();
                                    NavHostFragment.findNavController(this).popBackStack();
                                },
                                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show()))
                .show();
    }

    private EstadoCampeonato estadoElegido() {
        int id = b.chipsEstado.getCheckedChipId();
        if (id == R.id.estEnCurso) return EstadoCampeonato.EN_CURSO;
        if (id == R.id.estFinalizado) return EstadoCampeonato.FINALIZADO;
        return EstadoCampeonato.PROGRAMADO;
    }

    private static int idChip(EstadoCampeonato e) {
        switch (e) {
            case EN_CURSO: return R.id.estEnCurso;
            case FINALIZADO: return R.id.estFinalizado;
            default: return R.id.estProgramado;
        }
    }

    private static Integer entero(String s) {
        try { return s.matches("\\d{1,4}") ? Integer.valueOf(s) : null; } catch (NumberFormatException e) { return null; }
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
