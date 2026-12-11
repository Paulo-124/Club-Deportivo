package com.club.deportivo.ui.campeonatos;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemCampeonatoBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.util.Fechas;
import java.util.ArrayList;
import java.util.List;

public class CampeonatoAdapter extends RecyclerView.Adapter<CampeonatoAdapter.Holder> {

    public interface OnCampeonatoClick { void alPulsar(Campeonato c); }

    private final List<Campeonato> datos = new ArrayList<>();
    private final OnCampeonatoClick listener;

    public CampeonatoAdapter(OnCampeonatoClick listener) {
        this.listener = listener;
    }

    public void setDatos(List<Campeonato> nuevos) {
        datos.clear();
        datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int tipo) {
        return new Holder(ItemCampeonatoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int posicion) {
        Campeonato c = datos.get(posicion);
        Context ctx = h.b.getRoot().getContext();
        h.b.tvTitulo.setText(c.titulo());
        h.b.tvFechas.setText(ctx.getString(R.string.campeonato_fechas, Fechas.vista(c.fechaInicio), Fechas.vista(c.fechaFin)));
        h.b.tvPuntos.setText(ctx.getString(R.string.campeonato_puntos, c.puntosVictoria, c.puntosEmpate));
        h.b.tvEstado.setText(c.estado.etiqueta);
        h.b.tvEquipos.setText(ctx.getString(R.string.campeonato_equipos, c.totalEquipos));
        h.b.getRoot().setOnClickListener(v -> listener.alPulsar(c));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemCampeonatoBinding b;
        Holder(ItemCampeonatoBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
