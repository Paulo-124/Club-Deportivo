package com.club.deportivo.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;
import com.club.deportivo.R;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class FotoUtils {
    private static final int LADO_MAX = 512;

    private FotoUtils() { }

    /** Lee una imagen de la galería reduciéndola para no gastar memoria. */
    public static Bitmap decodificar(Context c, Uri uri) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        o.inSampleSize = muestreo(o.outWidth, o.outHeight, LADO_MAX);
        o.inJustDecodeBounds = false;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            if (b == null) throw new IOException("Imagen no válida");
            return b;
        }
    }

    /** Guarda la foto en el almacenamiento privado de la app y borra la anterior. Devuelve la ruta. */
    public static String guardar(Context c, long personaId, Bitmap bmp, String rutaAnterior) throws IOException {
        return guardarImagen(c, "persona_" + personaId, bmp, rutaAnterior);
    }

    /** Igual que guardar, para el logotipo de un equipo. */
    public static String guardarLogo(Context c, long equipoId, Bitmap bmp, String rutaAnterior) throws IOException {
        return guardarImagen(c, "equipo_" + equipoId, bmp, rutaAnterior);
    }

    private static String guardarImagen(Context c, String prefijo, Bitmap bmp, String rutaAnterior) throws IOException {
        File dir = new File(c.getFilesDir(), "fotos");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("No se pudo crear la carpeta de fotos");
        File destino = new File(dir, prefijo + "_" + System.currentTimeMillis() + ".jpg");
        Bitmap reducida = bmp;
        int mayor = Math.max(bmp.getWidth(), bmp.getHeight());
        if (mayor > LADO_MAX) {
            float k = (float) LADO_MAX / mayor;
            reducida = Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * k), Math.round(bmp.getHeight() * k), true);
        }
        try (FileOutputStream out = new FileOutputStream(destino)) {
            reducida.compress(Bitmap.CompressFormat.JPEG, 85, out);
        }
        if (rutaAnterior != null && !rutaAnterior.equals(destino.getAbsolutePath())) {
            //noinspection ResultOfMethodCallIgnored
            new File(rutaAnterior).delete();
        }
        return destino.getAbsolutePath();
    }

    /** Muestra la foto o el ícono por defecto si no hay. */
    public static void mostrar(ImageView vista, String ruta) {
        if (ruta != null && new File(ruta).exists()) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(ruta, o);
            o.inSampleSize = muestreo(o.outWidth, o.outHeight, 256);
            o.inJustDecodeBounds = false;
            Bitmap b = BitmapFactory.decodeFile(ruta, o);
            if (b != null) {
                vista.setImageBitmap(b);
                return;
            }
        }
        vista.setImageResource(R.drawable.ic_person);
    }

    /** Muestra el logotipo, o el ícono de equipo (con margen) si no hay. */
    public static void mostrarLogo(ImageView vista, String ruta) {
        int margen = Math.round(12 * vista.getResources().getDisplayMetrics().density);
        if (ruta != null && new File(ruta).exists()) {
            vista.setPadding(0, 0, 0, 0);
            mostrar(vista, ruta);
        } else {
            vista.setPadding(margen, margen, margen, margen);
            vista.setImageResource(R.drawable.ic_group);
        }
    }

    private static int muestreo(int ancho, int alto, int objetivo) {
        int k = 1;
        while (ancho / (k * 2) >= objetivo && alto / (k * 2) >= objetivo) k *= 2;
        return k;
    }
}
