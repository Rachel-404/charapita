package com.charapita.sistema.util;

/**
 * Validaciones de documentos de identidad SUNAT (DNI/RUC módulo 11) y datos de contacto.
 */
public final class SunatDocumentoValidator {

    private static final int[] RUC_FACTORES = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private SunatDocumentoValidator() {
    }

    public static boolean isDniValido(String dni) {
        if (dni == null) {
            return false;
        }
        String clean = dni.trim();
        return clean.matches("^[0-9]{8}$") && !"00000000".equals(clean);
    }

    public static boolean isRucValido(String ruc) {
        if (ruc == null) {
            return false;
        }
        String clean = ruc.trim();
        if (!clean.matches("^(10|15|17|20)[0-9]{9}$")) {
            return false;
        }
        int suma = 0;
        for (int i = 0; i < RUC_FACTORES.length; i++) {
            suma += (clean.charAt(i) - '0') * RUC_FACTORES[i];
        }
        int complemento = 11 - (suma % 11);
        int digitoEsperado = (complemento == 10) ? 0 : (complemento == 11 ? 1 : complemento);
        return digitoEsperado == (clean.charAt(10) - '0');
    }

    public static boolean isTelefonoValido(String tel) {
        if (tel == null || tel.isBlank()) {
            return true;
        }
        String clean = tel.trim().replaceAll("[\\s-]+", "");
        return clean.matches("^\\+?[0-9]{7,15}$");
    }

    public static boolean isCorreoValido(String correo) {
        if (correo == null || correo.isBlank()) {
            return true;
        }
        String clean = correo.trim();
        return clean.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }
}
