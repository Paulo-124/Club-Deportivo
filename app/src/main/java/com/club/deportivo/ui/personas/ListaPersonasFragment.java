package com.club.deportivo.ui.personas;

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
import androidx.appcompat.widget.PopupMenu;
import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.databinding.FragmentListaPersonasBinding;
import com.club.deportivo.model.FiltroPersonas;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.util.AppExecutors;
import com.google.android.material.tabs.TabLayout;
import java.util.List;

/** Lista con búsqueda, pestañas (Todos / Jugadores / Delegados) y filtros de estado y posición. */
public class ListaPersonasFragment extends Fragment {
    private FragmentListaPersonasBinding b;
    private PersonaDao dao;
    private PersonaAdapter adapter;
    private final FiltroPersonas filtro = new FiltroPersonas();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable busquedaPendiente;
    private int ultimaSolicitud = 0;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentListaPersonasBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new PersonaDao(requireContext());
        adapter = new PersonaAdapter(this::abrirDetalle);
        b.rvPersonas.setAdapter(adapter);

        b.swipe.setOnRefreshListener(this::cargar);
        b.btnReintentar.setOnClickListener(v -> cargar());
        b.fabNuevaPersona.setOnClickListener(v -> abrirFormulario());
        b.btnVacioAgregar.setOnClickListener(v -> abrirFormulario());

        // Búsqueda: espera 300 ms sin teclear para no consultar la base en cada letra.
        b.etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                filtro.texto = s.toString();
                if (busquedaPendiente != null) handler.removeCallbacks(busquedaPendiente);
                busquedaPendiente = ListaPersonasFragment.this::cargar;
                handler.postDelayed(busquedaPendiente, 300);
            }
        });

        b.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                filtro.tipo = FiltroPersonas.Tipo.values()[tab.getPosition()];
                cargar();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        b.chipActivos.setChecked(filtro.activos);
        b.chipInactivos.setChecked(filtro.inactivos);
        b.chipActivos.setOnCheckedChangeListener((c, marcado) -> { filtro.activos = marcado; cargar(); });
        b.chipInactivos.setOnCheckedChangeListener((c, marcado) -> { filtro.inactivos = marcado; cargar(); });
        b.chipPosicion.setOnClickListener(this::elegirPosicion);
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();               // refresca al volver del formulario o del detalle
    }

    private void cargar() {
        if (b == null) return;
        final int solicitud = ++ultimaSolicitud;
        final FiltroPersonas f = filtro.copia();
        b.estadoError.setVisibility(View.GONE);
        b.estadoVacio.setVisibility(View.GONE);
        if (!b.swipe.isRefreshing()) b.progress.setVisibility(View.VISIBLE);

        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> dao.listar(f),
                (List<Persona> lista) -> {
                    if (solicitud != ultimaSolicitud) return;       // llegó una respuesta vieja: se ignora
                    b.progress.setVisibility(View.GONE);
                    b.swipe.setRefreshing(false);
                    adapter.setDatos(lista);
                    b.estadoVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
                },
                e -> {
                    if (solicitud != ultimaSolicitud) return;
                    b.progress.setVisibility(View.GONE);
                    b.swipe.setRefreshing(false);
                    b.estadoError.setVisibility(View.VISIBLE);
                });
    }

    private void elegirPosicion(View ancla) {
        PopupMenu menu = new PopupMenu(requireContext(), ancla);
        menu.getMenu().add(0, 0, 0, R.string.posicion_todas);
        for (Posicion p : Posicion.values()) {
            menu.getMenu().add(0, p.ordinal() + 1, p.ordinal() + 1, p.etiqueta);
        }
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            filtro.posicion = id == 0 ? null : Posicion.values()[id - 1];
            b.chipPosicion.setText(filtro.posicion == null ? getString(R.string.chip_posicion)
                    : getString(filtro.posicion.etiqueta));
            cargar();
            return true;
        });
        menu.show();
    }

    private void abrirDetalle(Persona p) {
        Bundle args = new Bundle();
        args.putLong("personaId", p.id);
        NavHostFragment.findNavController(this).navigate(R.id.detallePersonaFragment, args);
    }

    private void abrirFormulario() {
        Bundle args = new Bundle();
        args.putLong("personaId", 0L);
        NavHostFragment.findNavController(this).navigate(R.id.formularioPersonaFragment, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        b = null;
    }
}
