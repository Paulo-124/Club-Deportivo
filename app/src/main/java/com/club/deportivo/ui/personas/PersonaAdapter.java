package com.club.deportivo.ui.personas;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemPersonaBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.util.FotoUtils;
import com.google.android.material.color.MaterialColors;
import java.util.ArrayList;
import java.util.List;

/** Lista de personas. También sirve para elegir una persona en el formulario de usuario (seleccionadoId). */
public class PersonaAdapter extends RecyclerView.Adapter<PersonaAdapter.Holder> {

    public interface OnPersonaClick { void alPulsar(Persona p); }

    private final List<Persona> datos = new ArrayList<>();
    private final OnPersonaClick listener;
    private long seleccionadoId = -1;

    public PersonaAdapter(OnPersonaClick listener) {
        this.listener = listener;
    }

    public void setDatos(List<Persona> nuevos) {
        datos.clear();
        datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    public void setSeleccionado(long id) {
        seleccionadoId = id;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int tipo) {
        return new Holder(ItemPersonaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int posicion) {
        Persona p = datos.get(posicion);
        ItemPersonaBinding v = h.b;

        v.tvNombre.setText(p.apellidos + ", " + p.nombre);
        v.chipJugador.setVisibility(p.esJugador ? View.VISIBLE : View.GONE);
        v.chipDelegado.setVisibility(p.esDelegado ? View.VISIBLE : View.GONE);
        v.chipPosicionItem.setVisibility(p.posicion != null ? View.VISIBLE : View.GONE);
        if (p.posicion != null) v.chipPosicionItem.setText(p.posicion.etiqueta);
        // Los chips son solo informativos: que no se traguen el clic de la fila.
        for (View chip : new View[]{v.chipJugador, v.chipDelegado, v.chipPosicionItem}) {
            chip.setClickable(false);
            chip.setFocusable(false);
        }

        v.tvSecundario.setText(v.getRoot().getContext().getString(R.string.lbl_dni) + " " + p.dni
                + " · " + v.getRoot().getContext().getString(R.string.anios, p.edad()));
        v.tvEstado.setText(p.activo ? R.string.estado_activo : R.string.estado_inactivo);
        v.ivAcceso.setVisibility(p.tieneAcceso ? View.VISIBLE : View.INVISIBLE);
        FotoUtils.mostrar(v.ivAvatar, p.foto);

        v.getRoot().setBackgroundColor(p.id == seleccionadoId
                ? MaterialColors.getColor(v.getRoot(), com.google.android.material.R.attr.colorSecondaryContainer)
                : android.graphics.Color.TRANSPARENT);
        v.getRoot().setOnClickListener(x -> listener.alPulsar(p));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemPersonaBinding b;
        Holder(ItemPersonaBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
