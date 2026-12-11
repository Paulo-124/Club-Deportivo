package com.club.deportivo.ui.equipos;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemInscripcionBinding;
import com.club.deportivo.model.Inscripcion;
import com.club.deportivo.util.Fechas;
import java.util.ArrayList;
import java.util.List;

public class InscripcionAdapter extends RecyclerView.Adapter<InscripcionAdapter.Holder> {

    public interface OnInscripcionClick { void alPulsar(Inscripcion i); }

    private final List<Inscripcion> datos = new ArrayList<>();
    private final OnInscripcionClick listener;

    public InscripcionAdapter(OnInscripcionClick listener) {
        this.listener = listener;
    }

    public void setDatos(List<Inscripcion> nuevos) {
        datos.clear();
        datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int tipo) {
        return new Holder(ItemInscripcionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int posicion) {
        Inscripcion i = datos.get(posicion);
        Context c = h.b.getRoot().getContext();
        h.b.tvCampeonato.setText(i.campeonatoTitulo);
        h.b.tvDetalle.setText(c.getString(R.string.inscripcion_detalle, Fechas.vista(i.fechaInscripcion), i.registradoPorEmail));
        h.b.tvEstado.setText(i.campeonatoEstado.etiqueta);
        h.b.getRoot().setOnClickListener(v -> listener.alPulsar(i));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemInscripcionBinding b;
        Holder(ItemInscripcionBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
