package com.club.deportivo.ui.inicio;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.databinding.FragmentInicioBinding;
import com.club.deportivo.model.ResumenInicio;
import com.club.deportivo.util.AppExecutors;

public class InicioFragment extends Fragment {
    private FragmentInicioBinding b;
    private PersonaDao dao;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentInicioBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new PersonaDao(requireContext());
        b.btnReintentar.setOnClickListener(v -> cargar());
        b.btnCampeonatos.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.listaCampeonatosFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        b.estadoError.setVisibility(View.GONE);
        b.progress.setVisibility(View.VISIBLE);
        AppExecutors.ejecutar(getViewLifecycleOwner(), dao::resumen,
                (ResumenInicio r) -> {
                    b.progress.setVisibility(View.GONE);
                    b.contenido.setVisibility(View.VISIBLE);
                    b.tvJugadores.setText(String.valueOf(r.jugadores));
                    b.tvDelegados.setText(String.valueOf(r.delegados));
                    b.tvMenores.setText(String.valueOf(r.menoresDeEdad));
                    b.tvSinAcceso.setText(String.valueOf(r.sinAcceso));
                },
                e -> {
                    b.progress.setVisibility(View.GONE);
                    b.contenido.setVisibility(View.GONE);
                    b.estadoError.setVisibility(View.VISIBLE);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
