package com.club.deportivo.ui.campeonatos;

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
import com.club.deportivo.data.InscripcionDao;
import com.club.deportivo.databinding.FragmentListaCampeonatosBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.Inscripcion;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

/** Lista de campeonatos. El administrador los crea y edita; el delegado solo los consulta. */
public class ListaCampeonatosFragment extends Fragment {
    private FragmentListaCampeonatosBinding b;
    private CampeonatoDao dao;
    private InscripcionDao inscripcionDao;
    private SessionManager sesion;
    private CampeonatoAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentListaCampeonatosBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new CampeonatoDao(requireContext());
        inscripcionDao = new InscripcionDao(requireContext());
        sesion = new SessionManager(requireContext());

        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        adapter = new CampeonatoAdapter(this::alPulsar);
        b.rvCampeonatos.setAdapter(adapter);
        b.swipe.setOnRefreshListener(this::cargar);
        b.btnReintentar.setOnClickListener(v -> cargar());
        b.fabNuevoCampeonato.setVisibility(sesion.esAdmin() ? View.VISIBLE : View.GONE);
        b.fabNuevoCampeonato.setOnClickListener(v -> abrirFormulario(0L));
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        b.estadoError.setVisibility(View.GONE);
        b.estadoVacio.setVisibility(View.GONE);
        if (!b.swipe.isRefreshing()) b.progress.setVisibility(View.VISIBLE);
        AppExecutors.ejecutar(getViewLifecycleOwner(), dao::listar,
                (List<Campeonato> lista) -> {
                    b.progress.setVisibility(View.GONE);
                    b.swipe.setRefreshing(false);
                    adapter.setDatos(lista);
                    b.estadoVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
                },
                e -> {
                    b.progress.setVisibility(View.GONE);
                    b.swipe.setRefreshing(false);
                    b.estadoError.setVisibility(View.VISIBLE);
                });
    }

    private void alPulsar(Campeonato c) {
        if (sesion.esAdmin()) {
            abrirFormulario(c.id);
            return;
        }
        // Delegado: solo consulta, ve qué equipos están inscritos.
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> inscripcionDao.listarPorCampeonato(c.id),
                (List<Inscripcion> lista) -> {
                    StringBuilder sb = new StringBuilder();
                    if (lista.isEmpty()) {
                        sb.append(getString(R.string.campeonato_sin_equipos));
                    } else {
                        sb.append(getString(R.string.campeonato_equipos_inscritos));
                        for (Inscripcion i : lista) sb.append("\n• ").append(i.equipoNombre);
                    }
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle(c.titulo())
                            .setMessage(sb.toString())
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void abrirFormulario(long campeonatoId) {
        Bundle args = new Bundle();
        args.putLong("campeonatoId", campeonatoId);
        NavHostFragment.findNavController(this).navigate(R.id.formularioCampeonatoFragment, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
