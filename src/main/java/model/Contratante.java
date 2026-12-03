package model;

import java.util.Objects;

public class Contratante {

    private final String codigo;
    private String nombre;
    private String correo;

    public Contratante(String codigo, String nombre, String correo) {
        if (!esCodigoValido(codigo)) {
            throw new ValidacionException("El código del contratante debe tener formato ENT-0000.");
        }
        this.codigo = codigo.trim().toUpperCase();
        setNombre(nombre);
        setCorreo(correo);
    }

    private boolean esCodigoValido(String codigo) {
        if (codigo == null) {
            return false;
        }
        String texto = codigo.trim().toUpperCase();
        if (texto.length() != 8 || !texto.startsWith("ENT-")) {
            return false;
        }
        for (int i = 4; i < 8; i++) {
            if (!Character.isDigit(texto.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new ValidacionException("El nombre del contratante es obligatorio.");
        }
        if (nombre.trim().length() > 100) {
            throw new ValidacionException("El nombre no puede superar los 100 caracteres.");
        }
        this.nombre = nombre.trim();
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        if (correo == null || correo.trim().isEmpty()) {
            throw new ValidacionException("El correo del contratante es obligatorio.");
        }
        String valor = correo.trim();
        int arroba = valor.indexOf('@');
        int punto = valor.lastIndexOf('.');
        if (arroba <= 0 || punto <= arroba + 1 || punto >= valor.length() - 1) {
            throw new ValidacionException("Ingrese un correo electrónico válido (ej. contacto@empresa.cl).");
        }
        if (valor.length() > 120) {
            throw new ValidacionException("El correo no puede superar los 120 caracteres.");
        }
        this.correo = valor;
    }

    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Contratante)) return false;
        Contratante that = (Contratante) o;
        return Objects.equals(codigo, that.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }
}