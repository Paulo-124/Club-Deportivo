package com.club.deportivo.ui.equipos;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.EquipoDao;
import com.club.deportivo.databinding.FragmentListaEquiposBinding;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.SessionManager;
import java.util.List;

/** Lista de equipos. El administrador crea cualquiera; un delegado, solo el suyo (y solo si aún no tiene). */
public class ListaEquiposFragment extends Fragment {
    private FragmentListaEquiposBinding b;
    private EquipoDao dao;
    private SessionManager sesion;
    private EquipoAdapter adapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable busquedaPendiente;
    private String texto = "";
    private int ultimaSolicitud = 0;

    private static class Datos {
        List<Equipo> lista;
        boolean puedeCrear;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentListaEquiposBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new EquipoDao(requireContext());
        sesion = new SessionManager(requireContext());
        adapter = new EquipoAdapter(e -> {
            Bundle args = new Bundle();
            args.putLong("equipoId", e.id);
            NavHostFragment.findNavController(this).navigate(R.id.detalleEquipoFragment, args);
        });
        b.rvEquipos.setAdapter(adapter);
        b.swipe.setOnRefreshListener(this::cargar);
        b.btnReintentar.setOnClickListener(v -> cargar());
        b.fabNuevoEquipo.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong("equipoId", 0L);
            NavHostFragment.findNavController(this).navigate(R.id.formularioEquipoFragment, args);
        });
        b.etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                texto = s.toString();
                if (busquedaPendiente != null) handler.removeCallbacks(busquedaPendiente);
                busquedaPendiente = ListaEquiposFragment.this::cargar;
                handler.postDelayed(busquedaPendiente, 300);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        if (b == null) return;
        final int solicitud = ++ultimaSolicitud;
        final String filtro = texto;
        b.estadoError.setVisibility(View.GONE);
        b.estadoVacio.setVisibility(View.GONE);
        if (!b.swipe.isRefreshing()) b.progress.setVisibility(View.VISIBLE);

        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    Datos d = new Datos();
                    d.lista = dao.listar(filtro);
                    d.puedeCrear = sesion.esAdmin()
                            || (sesion.esDelegado() && sesion.getPersonaId() != 0L
                                && dao.obtenerPorPersonaId(sesion.getPersonaId()) == null);
                    return d;
                },
                d -> {
                    if (solicitud != ultimaSolicitud) return;
                    b.progress.setVisibility(View.GONE);
                    b.swipe.setRefreshing(false);
                    adapter.setDatos(d.lista);
                    b.estadoVacio.setVisibility(d.lista.isEmpty() ? View.VISIBLE : View.GONE);
                    b.fabNuevoEquipo.setVisibility(d.puedeCrear ? View.VISIBLE : View.GONE);
                },
                e -> {
                    if (solicitud != ultimaSolicitud) return;
                    b.progress.setVisibility(View.GONE);
                    b.swipe.setRefreshing(false);
                    b.estadoError.setVisibility(View.VISIBLE);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        b = null;
    }
}
