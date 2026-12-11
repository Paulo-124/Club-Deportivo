package com.club.deportivo.ui.perfil;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.databinding.FragmentPerfilJugadorBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.ui.login.CambiarClaveActivity;
import com.club.deportivo.ui.login.LoginActivity;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Perfil de quien ingresó. Es la única pantalla del jugador; admin y delegado la ven en la pestaña Perfil. */
public class PerfilFragment extends Fragment {
    private FragmentPerfilJugadorBinding b;
    private PersonaDao dao;
    private SessionManager sesion;
    private Persona persona;

    private final ActivityResultLauncher<String> galeria =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::alElegirDeGaleria);
    private final ActivityResultLauncher<Void> camara =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), this::guardarFoto);

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        b = FragmentPerfilJugadorBinding.inflate(inflater, parent, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        dao = new PersonaDao(requireContext());
        sesion = new SessionManager(requireContext());

        b.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_cambiar_clave) {
                startActivity(new Intent(requireContext(), CambiarClaveActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_cerrar_sesion) {
                sesion.cerrar();
                startActivity(new Intent(requireContext(), LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                requireActivity().finish();
                return true;
            }
            return false;
        });
        b.btnCambiarFoto.setOnClickListener(v -> elegirOrigenFoto());
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        long personaId = sesion.getPersonaId();
        if (personaId == 0L) {                           // cuenta técnica: no hay persona
            mostrarSinPersona();
            return;
        }
        AppExecutors.ejecutar(getViewLifecycleOwner(), () -> dao.obtener(personaId),
                p -> {
                    persona = p;
                    if (p == null) mostrarSinPersona(); else mostrar(p);
                },
                e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_LONG).show());
    }

    private void mostrar(Persona p) {
        FotoUtils.mostrar(b.ivFoto, p.foto);
        b.tvNombreCompleto.setText(p.nombreCompleto());
        b.chipPosicion.setVisibility(p.posicion != null ? View.VISIBLE : View.GONE);
        if (p.posicion != null) b.chipPosicion.setText(p.posicion.etiqueta);
        b.chipEstado.setText(p.activo ? R.string.estado_activo : R.string.estado_inactivo);
        b.tvEdad.setText(getString(R.string.anios, p.edad()));
        b.tvDni.setText(p.dni);
        b.tvNacimiento.setText(LocalDate.parse(p.fechaNacimiento).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        b.btnCambiarFoto.setVisibility(View.VISIBLE);
    }

    private void mostrarSinPersona() {
        b.tvNombreCompleto.setText(sesion.getEmail());
        b.chipPosicion.setText(sesion.getRol() == null ? "" : sesion.getRol().name());
        b.chipEstado.setVisibility(View.GONE);
        b.tvEdad.setText(R.string.sin_dato);
        b.tvDni.setText(R.string.sin_dato);
        b.tvNacimiento.setText(R.string.sin_dato);
        b.btnCambiarFoto.setVisibility(View.GONE);       // sin persona no hay a quién ponerle foto
    }

    private void elegirOrigenFoto() {
        String[] opciones = {getString(R.string.foto_camara), getString(R.string.foto_galeria)};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.foto_origen_titulo)
                .setItems(opciones, (d, cual) -> {
                    if (cual == 0) camara.launch(null); else galeria.launch("image/*");
                })
                .show();
    }

    private void alElegirDeGaleria(Uri uri) {
        if (uri == null) return;
        AppExecutors.ejecutar(getViewLifecycleOwner(),
                () -> FotoUtils.decodificar(requireContext().getApplicationContext(), uri),
                this::guardarFoto,
                e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_LONG).show());
    }

    private void guardarFoto(@Nullable Bitmap bmp) {
        if (bmp == null || persona == null) return;
        final long id = persona.id;
        final String anterior = persona.foto;
        final android.content.Context app = requireContext().getApplicationContext();
        AppExecutors.ejecutar(getViewLifecycleOwner(),
                () -> {
                    String ruta = FotoUtils.guardar(app, id, bmp, anterior);
                    dao.actualizarFoto(id, ruta);
                    return ruta;
                },
                ruta -> {
                    persona.foto = ruta;
                    FotoUtils.mostrar(b.ivFoto, ruta);
                    Toast.makeText(requireContext(), R.string.foto_guardada, Toast.LENGTH_SHORT).show();
                },
                e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_LONG).show());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
