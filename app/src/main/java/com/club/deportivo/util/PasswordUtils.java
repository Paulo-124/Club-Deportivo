package com.club.deportivo.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash PBKDF2 con sal. La contraseña nunca se guarda en texto plano. */
public final class PasswordUtils {
    private static final int ITERACIONES = 60_000;
    private static final int BITS_CLAVE = 256;
    private static final int BYTES_SAL = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtils() { }

    public static String generarSalt() {
        byte[] sal = new byte[BYTES_SAL];
        RANDOM.nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    public static String hash(String clave, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), Base64.getDecoder().decode(salt), ITERACIONES, BITS_CLAVE);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(h);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular el hash", e);
        }
    }

    /** Comparación en tiempo constante. */
    public static boolean verificar(String clave, String salt, String hashGuardado) {
        if (clave == null || salt == null || hashGuardado == null) return false;
        byte[] a = hash(clave, salt).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] b = hashGuardado.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }

    /** Mínimo 8 caracteres, con mayúscula, minúscula y número. */
    public static boolean esValida(String clave) {
        return fuerza(clave) >= 4;
    }

    /** 0 a 4: longitud ≥ 8, mayúscula, minúscula y dígito. */
    public static int fuerza(String clave) {
        if (clave == null) return 0;
        int puntos = 0;
        if (clave.length() >= 8) puntos++;
        if (clave.matches(".*[A-Z].*")) puntos++;
        if (clave.matches(".*[a-z].*")) puntos++;
        if (clave.matches(".*\\d.*")) puntos++;
        return puntos;
    }
}
