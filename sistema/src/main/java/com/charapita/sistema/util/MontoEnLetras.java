package com.charapita.sistema.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Convierte importes monetarios en soles (PEN) a su representación literal según formato SUNAT.
 */
public final class MontoEnLetras {

    private static final String[] UNIDADES = {
        "", "UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE",
        "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISEIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE",
        "VEINTE", "VEINTIUNO", "VEINTIDOS", "VEINTITRES", "VEINTICUATRO", "VEINTICINCO", "VEINTISEIS", "VEINTISIETE",
        "VEINTIOCHO", "VEINTINUEVE"
    };

    private static final String[] DECENAS = {
        "", "", "", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA", "OCHENTA", "NOVENTA"
    };

    private static final String[] CENTENAS = {
        "", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS", "QUINIENTOS",
        "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"
    };

    private MontoEnLetras() {
    }

    public static String convertir(BigDecimal monto) {
        BigDecimal normalizado = (monto == null || monto.compareTo(BigDecimal.ZERO) < 0)
                ? BigDecimal.ZERO
                : monto.setScale(2, RoundingMode.HALF_UP);

        long entero = normalizado.longValue();
        int centimos = normalizado.remainder(BigDecimal.ONE).movePointRight(2).abs().intValue();

        String letras = entero == 0 ? "CERO" : convertirEntero(entero);
        return String.format("%s CON %02d/100 SOLES", letras, centimos);
    }

    private static String convertirEntero(long n) {
        if (n < 1000) {
            return convertirGrupo((int) n, false);
        }
        if (n < 1_000_000) {
            long miles = n / 1000;
            int resto = (int) (n % 1000);
            String parteMiles = miles == 1 ? "MIL" : convertirGrupo((int) miles, true) + " MIL";
            return resto == 0 ? parteMiles : parteMiles + " " + convertirGrupo(resto, false);
        }
        if (n <= 999_999_999L) {
            long millones = n / 1_000_000;
            long resto = n % 1_000_000;
            String parteMillones = millones == 1
                    ? "UN MILLON"
                    : convertirGrupo((int) millones, true) + " MILLONES";
            return resto == 0 ? parteMillones : parteMillones + " " + convertirEntero(resto);
        }
        return String.valueOf(n);
    }

    private static String convertirGrupo(int n, boolean apocope) {
        if (n == 0) {
            return "";
        }
        if (n == 100) {
            return "CIEN";
        }
        int c = n / 100;
        int d = n % 100;
        StringBuilder sb = new StringBuilder();
        if (c > 0) {
            sb.append(CENTENAS[c]);
        }
        if (d > 0) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(convertirDecena(d, apocope));
        }
        return sb.toString();
    }

    private static String convertirDecena(int n, boolean apocope) {
        if (n < 30) {
            if (apocope) {
                if (n == 1) {
                    return "UN";
                }
                if (n == 21) {
                    return "VEINTIUN";
                }
            }
            return UNIDADES[n];
        }
        int dec = n / 10;
        int uni = n % 10;
        if (uni == 0) {
            return DECENAS[dec];
        }
        String uniTxt = (apocope && uni == 1) ? "UN" : UNIDADES[uni];
        return DECENAS[dec] + " Y " + uniTxt;
    }
}
