package com.archivo.conversion;

import java.util.ArrayList;
import java.util.List;

/** Lector/escritor CSV sencillo (RFC 4180, detecta ',' ';' o tabulador). */
final class Csv {
    private Csv() {}

    static List<List<String>> leer(String texto) {
        char sep = detectarSeparador(texto);
        List<List<String>> filas = new ArrayList<>();
        List<String> fila = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean comillas = false;
        for (int i = 0; i < texto.length(); i++) {
            char ch = texto.charAt(i);
            if (comillas) {
                if (ch == '"') {
                    if (i + 1 < texto.length() && texto.charAt(i + 1) == '"') { campo.append('"'); i++; }
                    else comillas = false;
                } else campo.append(ch);
            } else if (ch == '"') {
                comillas = true;
            } else if (ch == sep) {
                fila.add(campo.toString()); campo.setLength(0);
            } else if (ch == '\n' || ch == '\r') {
                if (ch == '\r' && i + 1 < texto.length() && texto.charAt(i + 1) == '\n') i++;
                fila.add(campo.toString()); campo.setLength(0);
                filas.add(fila); fila = new ArrayList<>();
            } else campo.append(ch);
        }
        if (campo.length() > 0 || !fila.isEmpty()) { fila.add(campo.toString()); filas.add(fila); }
        return filas;
    }

    static String escribir(List<List<String>> filas) {
        StringBuilder sb = new StringBuilder();
        for (List<String> fila : filas) {
            for (int i = 0; i < fila.size(); i++) {
                if (i > 0) sb.append(',');
                String v = fila.get(i);
                if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
                    sb.append('"').append(v.replace("\"", "\"\"")).append('"');
                } else sb.append(v);
            }
            sb.append("\r\n");
        }
        return sb.toString();
    }

    private static char detectarSeparador(String t) {
        int fin = t.indexOf('\n');
        String l = fin < 0 ? t : t.substring(0, fin);
        int coma = l.length() - l.replace(",", "").length();
        int pyc = l.length() - l.replace(";", "").length();
        int tab = l.length() - l.replace("\t", "").length();
        if (tab > coma && tab > pyc) return '\t';
        return pyc > coma ? ';' : ',';
    }
}
