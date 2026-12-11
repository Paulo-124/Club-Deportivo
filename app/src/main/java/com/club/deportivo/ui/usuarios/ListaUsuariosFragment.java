package com.club.deportivo.ui.usuarios;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentListaUsuariosBinding;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.util.AppExecutors;
import java.util.List;

/** Solo el administrador ve esta pantalla (la pestaña Usuarios no existe en el menú del delegado). */
public class ListaUsuariosFragment extends Fragment {
    private FragmentListaUsuariosBinding b;
    private UsuarioDao dao;
    private UsuarioAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentListaUsuariosBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new UsuarioDao(requireContext());
        adapter = new UsuarioAdapter(u -> abrirFormulario(u.id));
        b.rvUsuarios.setAdapter(adapter);
        b.swipe.setOnRefreshListener(this::cargar);
        b.btnReintentar.setOnClickListener(v -> cargar());
        b.fabNuevoUsuario.setOnClickListener(v -> abrirFormulario(0L));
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
                (List<Usuario> lista) -> {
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

    private void abrirFormulario(long usuarioId) {
        Bundle args = new Bundle();
        args.putLong("usuarioId", usuarioId);
        NavHostFragment.findNavController(this).navigate(R.id.formularioUsuarioFragment, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
