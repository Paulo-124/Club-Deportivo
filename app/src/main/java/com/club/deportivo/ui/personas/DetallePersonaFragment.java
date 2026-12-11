package com.club.deportivo.ui.personas;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentDetallePersonaBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DetallePersonaFragment extends Fragment {
    private FragmentDetallePersonaBinding b;
    private PersonaDao personaDao;
    private UsuarioDao usuarioDao;
    private SessionManager sesion;
    private long personaId;
    private Persona persona;

    /** Persona + su usuario (si tiene), cargados juntos en segundo plano. */
    private static class Datos {
        Persona persona;
        Usuario usuario;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentDetallePersonaBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        personaDao = new PersonaDao(requireContext());
        usuarioDao = new UsuarioDao(requireContext());
        sesion = new SessionManager(requireContext());
        personaId = requireArguments().getLong("personaId");

        NavController nav = NavHostFragment.findNavController(this);
        b.toolbar.setNavigationOnClickListener(v -> nav.popBackStack());
        b.toolbar.setOnMenuItemClickListener(item -> {
            if (persona == null) return false;
            if (item.getItemId() == R.id.action_editar) {
                Bundle args = new Bundle();
                args.putLong("personaId", persona.id);
                nav.navigate(R.id.formularioPersonaFragment, args);
                return true;
            }
            if (item.getItemId() == R.id.action_desactivar) {
                confirmarCambioEstado();
                return true;
            }
            return false;
        });
        b.btnCrearAcceso.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong("personaId", personaId);
            nav.navigate(R.id.formularioUsuarioFragment, args);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> {
                    Datos d = new Datos();
                    d.persona = personaDao.obtener(personaId);
                    d.usuario = usuarioDao.obtenerPorPersonaId(personaId);
                    return d;
                },
                d -> {
                    if (d.persona == null) {
                        NavHostFragment.findNavController(this).popBackStack();
                        return;
                    }
                    persona = d.persona;
                    mostrar(d.persona, d.usuario);
                },
                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show());
    }

    private void mostrar(Persona p, @Nullable Usuario u) {
        FotoUtils.mostrar(b.ivFoto, p.foto);
        b.tvNombreCompleto.setText(p.nombreCompleto());
        b.chipJugador.setVisibility(p.esJugador ? View.VISIBLE : View.GONE);
        b.chipDelegado.setVisibility(p.esDelegado ? View.VISIBLE : View.GONE);
        b.chipEstado.setText(p.activo ? R.string.estado_activo : R.string.estado_inactivo);
        for (View chip : new View[]{b.chipJugador, b.chipDelegado, b.chipEstado}) chip.setClickable(false);

        b.tvDni.setText(p.dni);
        b.tvNacimiento.setText(LocalDate.parse(p.fechaNacimiento).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        b.tvEdad.setText(getString(R.string.anios, p.edad()));

        b.groupJugador.setVisibility(p.esJugador ? View.VISIBLE : View.GONE);
        b.tvPosicion.setText(p.posicion == null ? getString(R.string.sin_dato) : getString(p.posicion.etiqueta));

        b.groupDelegado.setVisibility(p.esDelegado ? View.VISIBLE : View.GONE);
        b.tvTelefono.setText(valor(p.telefono));
        b.tvCorreo.setText(valor(p.correo));
        b.btnLlamar.setOnClickListener(v -> abrir(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + p.telefono))));
        b.btnWhatsapp.setOnClickListener(v -> abrir(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/51" + p.telefono))));
        b.btnCorreo.setOnClickListener(v -> abrir(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + p.correo))));

        // Acceso a la app: todos lo ven, pero solo el administrador puede crearlo.
        boolean conAcceso = u != null;
        b.groupConAcceso.setVisibility(conAcceso ? View.VISIBLE : View.GONE);
        b.groupSinAcceso.setVisibility(conAcceso ? View.GONE : View.VISIBLE);
        b.btnCrearAcceso.setVisibility(sesion.esAdmin() && p.activo ? View.VISIBLE : View.GONE);
        if (conAcceso) {
            b.tvUsuarioEmail.setText(u.email);
            b.tvUsuarioRol.setText(u.rol.name());
            b.tvUsuarioEstado.setText(u.activo ? R.string.estado_activo : R.string.estado_inactivo);
        }

        // Permisos por rol: el delegado solo edita jugadores y nunca activa/desactiva.
        Menu menu = b.toolbar.getMenu();
        boolean puedeEditar = sesion.esAdmin() || (sesion.esDelegado() && p.esJugador && !p.esDelegado);
        menu.findItem(R.id.action_editar).setVisible(puedeEditar);
        menu.findItem(R.id.action_desactivar).setVisible(sesion.esAdmin());
        menu.findItem(R.id.action_desactivar).setTitle(p.activo ? R.string.menu_desactivar : R.string.menu_activar);
    }

    private void confirmarCambioEstado() {
        final boolean nuevoEstado = !persona.activo;
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(nuevoEstado ? R.string.confirmar_activar : R.string.confirmar_desactivar)
                .setNegativeButton(R.string.btn_cancelar, null)
                .setPositiveButton(R.string.btn_si, (d, w) ->
                        AppExecutors.ejecutar(getViewLifecycleOwner(),
                                () -> { personaDao.cambiarEstado(personaId, nuevoEstado); return true; },
                                ok -> {
                                    Snackbar.make(b.getRoot(), R.string.persona_estado_actualizado, Snackbar.LENGTH_SHORT).show();
                                    cargar();
                                },
                                e -> Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_LONG).show()))
                .show();
    }

    private void abrir(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Snackbar.make(b.getRoot(), R.string.error_generico, Snackbar.LENGTH_SHORT).show();
        }
    }

    private String valor(String s) {
        return s == null || s.isEmpty() ? getString(R.string.sin_dato) : s;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
