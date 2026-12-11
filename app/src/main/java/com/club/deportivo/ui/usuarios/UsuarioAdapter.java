package com.club.deportivo.ui.usuarios;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemUsuarioBinding;
import com.club.deportivo.model.Usuario;
import java.util.ArrayList;
import java.util.List;

public class UsuarioAdapter extends RecyclerView.Adapter<UsuarioAdapter.Holder> {

    public interface OnUsuarioClick { void alPulsar(Usuario u); }

    private final List<Usuario> datos = new ArrayList<>();
    private final OnUsuarioClick listener;

    public UsuarioAdapter(OnUsuarioClick listener) {
        this.listener = listener;
    }

    public void setDatos(List<Usuario> nuevos) {
        datos.clear();
        datos.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int tipo) {
        return new Holder(ItemUsuarioBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int posicion) {
        Usuario u = datos.get(posicion);
        Context c = h.b.getRoot().getContext();
        h.b.tvEmail.setText(u.email);
        h.b.tvDetalle.setText(u.rol.name() + " · "
                + (u.personaNombre != null ? u.personaNombre : c.getString(R.string.cuenta_tecnica)));
        h.b.tvEstado.setText(u.activo ? R.string.estado_activo : R.string.estado_inactivo);
        h.b.getRoot().setOnClickListener(v -> listener.alPulsar(u));
    }

    @Override
    public int getItemCount() {
        return datos.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemUsuarioBinding b;
        Holder(ItemUsuarioBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
