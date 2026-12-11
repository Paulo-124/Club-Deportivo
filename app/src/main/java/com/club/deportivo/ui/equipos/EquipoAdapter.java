package com.club.deportivo.ui.equipos;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemEquipoBinding;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.util.FotoUtils;
import java.util.ArrayList;
import java.util.List;

public class EquipoAdapter extends RecyclerView.Adapter<EquipoAdapter.Holder> {

    public interface OnEquipoClick { void alPulsar(Equipo e); }

    private final List<Equipo> datos = new ArrayList<>();
    private final OnEquipoClick listener;

    public EquipoAdapter(OnEquipoClick listener) {
        this.listener = listener;
    }

    public void setDatos(List<Equipo> nuevos) {
        datos.clear();
        datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int tipo) {
        return new Holder(ItemEquipoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int posicion) {
        Equipo e = datos.get(posicion);
        Context c = h.b.getRoot().getContext();
        h.b.tvNombre.setText(e.nombre);
        h.b.tvDelegado.setText(c.getString(R.string.lbl_delegado) + ": " + e.delegadoNombre);
        h.b.tvInscripciones.setText(c.getString(R.string.equipo_inscripciones, e.totalInscripciones));
        h.b.tvEstado.setText(e.estado.etiqueta);
        FotoUtils.mostrarLogo(h.b.ivLogo, e.logotipoUrl);
        h.b.getRoot().setOnClickListener(v -> listener.alPulsar(e));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemEquipoBinding b;
        Holder(ItemEquipoBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
