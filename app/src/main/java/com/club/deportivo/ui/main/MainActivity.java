package com.club.deportivo.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.club.deportivo.R;
import com.club.deportivo.databinding.ActivityMainBinding;
import com.club.deportivo.ui.login.LoginActivity;
import com.club.deportivo.util.SessionManager;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Contenedor único: cambia de pantalla reemplazando fragments. Cada rol ve un menú distinto. */
public class MainActivity extends AppCompatActivity {

    /** Pantallas "raíz": solo en ellas se ve la barra inferior. */
    private static final Set<Integer> DESTINOS_RAIZ = new HashSet<>(Arrays.asList(
            R.id.nav_inicio, R.id.nav_personas, R.id.nav_equipos, R.id.nav_usuarios, R.id.nav_perfil));

    private ActivityMainBinding b;
    private SessionManager sesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sesion = new SessionManager(this);
        if (!sesion.estaActiva()) {                         // sin sesión: de vuelta al login
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
            return;
        }
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        configurarNavegacion();
    }

    /** Guía 4, paso 7. */
    private void configurarNavegacion() {
        Fragment host = getSupportFragmentManager().findFragmentById(R.id.navHost);
        NavController nav = ((NavHostFragment) host).getNavController();

        NavGraph grafo = nav.getNavInflater().inflate(R.navigation.nav_graph);
        boolean jugador = sesion.esJugador();
        // IMPORTANTE: la pantalla inicial se fija ANTES de setGraph; después el grafo ya está en uso.
        grafo.setStartDestination(jugador ? R.id.nav_perfil : R.id.nav_inicio);
        nav.setGraph(grafo);

        if (jugador) {
            b.bottomNav.setVisibility(View.GONE);           // el jugador solo usa su perfil
            return;
        }

        b.bottomNav.getMenu().clear();
        b.bottomNav.inflateMenu(sesion.esAdmin() ? R.menu.menu_bottom_admin : R.menu.menu_bottom_delegado);
        NavigationUI.setupWithNavController(b.bottomNav, nav);

        // Ocultar la barra inferior en el detalle y en los formularios
        nav.addOnDestinationChangedListener((controller, destino, args) ->
                b.bottomNav.setVisibility(
                        DESTINOS_RAIZ.contains(destino.getId()) ? View.VISIBLE : View.GONE));
    }
}
