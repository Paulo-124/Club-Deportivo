package com.club.deportivo.ui.equipos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.CampeonatoDao;
import com.club.deportivo.data.EquipoDao;
import com.club.deportivo.data.InscripcionDao;
import com.club.deportivo.databinding.FragmentDetalleEquipoBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.Inscripcion;
import com.club.deportivo.model.ResultadoInscripcion;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

/** Detalle del equipo y sus inscripciones en campeonatos. */
public class DetalleEquipoFragment extends Fragment {
    private FragmentDetalleEquipoBinding b;
    private EquipoDao equipoDao;
    private CampeonatoDao campeonatoDao;
    private InscripcionDao inscripcionDao;
    private SessionManager sesion;
    private InscripcionAdapter adapter;
    private long equipoId;
    private Equipo equipo;
    private boolean puedeGestionar;

    private static class Datos {
        Equipo equipo;
        List<Inscripcion> inscripciones;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentDetalleEquipoBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        equipoDao = new EquipoDao(requireContext());
        campeonatoDao = new CampeonatoDao(requireContext());
        inscripcionDao = new InscripcionDao(requireContext());
        sesion = new SessionManager(requireContext());
        equipoId = requireArguments().getLong("equipoId");

        NavController nav = NavHostFragment.findNavController(this);
        b.toolbar.setNavigationOnClickListener(v -> nav.popBackStack());
        b.toolbar.setOnMenuItemClickListener(item -> {
            if (equipo == null) return false;
            if (item.getItemId() == R.id.action_editar) {
                Bundle args = new Bundle();
                args.putLong("equipoId", equipo.id);
                nav.navigate(R.id.formularioEquipoFragment, args);
                return true;
            }
            if (item.getItemId() == R.id.action_desactivar) {
                confirmarCambioEstado();
                return true;
            }
            return false;
        });

        adapter = new InscripcionAdapter(this::alPulsarInscripcion);
        b.rvInscripciones.setAdapter(adapter);
        b.btnInscribir.setOnClickListener(v -> elegirCampeonato());
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    Datos d = new Datos();
                    d.equipo = equipoDao.obtener(equipoId);
                    d.inscripciones = inscripcionDao.listarPorEquipo(equipoId);
                    return d;
                },
                d -> {
                    if (d.equipo == null) {
                        NavHostFragment.findNavController(this).popBackStack();
                        return;
                    }
                    equipo = d.equipo;
                    mostrar(d.equipo, d.inscripciones);
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void mostrar(Equipo e, List<Inscripcion> inscripciones) {
        FotoUtils.mostrarLogo(b.ivLogo, e.logotipoUrl);
        b.tvNombre.setText(e.nombre);
        b.chipEstado.setText(e.estado.etiqueta);
        b.chipEstado.setClickable(false);
        b.tvDelegado.setText(e.delegadoNombre);
        b.tvDniDelegado.setText(e.dniDelegado);

        adapter.setDatos(inscripciones);
        b.tvSinInscripciones.setVisibility(inscripciones.isEmpty() ? View.VISIBLE : View.GONE);

        // Permisos: el administrador gestiona todo; el delegado, solo su propio equipo.
        puedeGestionar = sesion.esAdmin()
                || (sesion.esDelegado() && e.delegadoPersonaId == sesion.getPersonaId());
        boolean activo = e.estado == EstadoEquipo.ACTIVO;
        b.btnInscribir.setVisibility(puedeGestionar && activo ? View.VISIBLE : View.GONE);
        if (puedeGestionar && !activo) {
            b.tvSinInscripciones.setVisibility(View.VISIBLE);
            b.tvSinInscripciones.setText(R.string.equipo_inactivo_aviso);
        } else {
            b.tvSinInscripciones.setText(R.string.sin_inscripciones);
        }

        Menu menu = b.toolbar.getMenu();
        menu.findItem(R.id.action_editar).setVisible(puedeGestionar);
        menu.findItem(R.id.action_desactivar).setVisible(sesion.esAdmin());
        menu.findItem(R.id.action_desactivar).setTitle(activo ? R.string.menu_desactivar : R.string.menu_activar);
    }

    // ------------------------------------------------------------- inscribir

    private void elegirCampeonato() {
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> campeonatoDao.disponiblesPara(equipoId),
                (List<Campeonato> lista) -> {
                    if (lista.isEmpty()) {
                        Snackbar.make(b.getRoot(), R.string.sin_campeonatos_disponibles, Snackbar.LENGTH_LONG).show();
                        return;
                    }
                    String[] titulos = new String[lista.size()];
                    for (int i = 0; i < titulos.length; i++) titulos[i] = lista.get(i).titulo();
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle(R.string.elegir_campeonato)
                            .setItems(titulos, (d, cual) -> inscribir(lista.get(cual).id))
                            .show();
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void inscribir(long campeonatoId) {
        final long usuarioId = sesion.getUsuarioId();
        AppExecutors.ejecutar(getViewLifecycleOwner(),
                () -> inscripcionDao.inscribir(campeonatoId, equipoId, usuarioId),
                (ResultadoInscripcion r) -> {
                    int mensaje;
                    switch (r) {
                        case OK: mensaje = R.string.inscripcion_ok; break;
                        case EQUIPO_INACTIVO: mensaje = R.string.inscripcion_equipo_inactivo; break;
                        case CAMPEONATO_CERRADO: mensaje = R.string.inscripcion_cerrado; break;
                        default: mensaje = R.string.inscripcion_repetida;
                    }
                    Snackbar.make(b.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
                    cargar();
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void alPulsarInscripcion(Inscripcion i) {
        if (!puedeGestionar) return;
        if (i.campeonatoEstado != EstadoCampeonato.PROGRAMADO) {
            Snackbar.make(b.getRoot(), R.string.inscripcion_no_anulable, Snackbar.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(getString(R.string.confirmar_anular, i.campeonatoTitulo))
                .setNegativeButton(R.string.btn_cancelar, null)
                .setPositiveButton(R.string.btn_anular, (d, w) ->
                        AppExecutors.ejecutar(getViewLifecycleOwner(),
                                () -> inscripcionDao.anular(i.idCampeonato, i.idEquipo),
                                ok -> {
                                    Snackbar.make(b.getRoot(), ok ? R.string.inscripcion_anulada : R.string.inscripcion_no_anulable,
                                            Snackbar.LENGTH_SHORT).show();
                                    cargar();
                                },
                                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show()))
                .show();
    }

    // ---------------------------------------------------------------- estado

    private void confirmarCambioEstado() {
        final boolean activar = equipo.estado == EstadoEquipo.INACTIVO;
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(activar ? R.string.confirmar_activar_equipo : R.string.confirmar_desactivar_equipo)
                .setNegativeButton(R.string.btn_cancelar, null)
                .setPositiveButton(R.string.btn_si, (d, w) ->
                        AppExecutors.ejecutar(getViewLifecycleOwner(),
                                () -> {
                                    equipoDao.cambiarEstado(equipoId, activar ? EstadoEquipo.ACTIVO : EstadoEquipo.INACTIVO);
                                    return true;
                                },
                                ok -> {
                                    Snackbar.make(b.getRoot(), R.string.persona_estado_actualizado, Snackbar.LENGTH_SHORT).show();
                                    cargar();
                                },
                                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show()))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
