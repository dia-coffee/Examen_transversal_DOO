package model;

import java.util.Objects;

public abstract class OrdenLimpieza implements Resumible {

    private final String codigo;
    private String descripcion;
    private int cantidadVisitas;
    private String estado;
    private Contratante contratante;

    public OrdenLimpieza(String codigo, String descripcion, int cantidadVisitas, Contratante contratante) {
        this(codigo, descripcion, cantidadVisitas, "PENDIENTE", contratante);
    }

    public OrdenLimpieza(String codigo, String descripcion, int cantidadVisitas, String estado, Contratante contratante) {
        if (!esCodigoValido(codigo)) {
            throw new ValidacionException("El código de la orden debe tener formato LIM-0000.");
        }
        this.codigo = codigo.trim().toUpperCase();
        setDescripcion(descripcion);
        setCantidadVisitas(cantidadVisitas);
        setEstado(estado);
        setContratante(contratante);
    }

    private boolean esCodigoValido(String codigo) {
        if (codigo == null) {
            return false;
        }
        String texto = codigo.trim().toUpperCase();
        if (texto.length() != 8 || !texto.startsWith("LIM-")) {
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

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new ValidacionException("La descripción de la orden es obligatoria.");
        }
        if (descripcion.trim().length() > 250) {
            throw new ValidacionException("La descripción no puede superar los 250 caracteres.");
        }
        this.descripcion = descripcion.trim();
    }

    public int getCantidadVisitas() {
        return cantidadVisitas;
    }

    public void setCantidadVisitas(int cantidadVisitas) {
        if (cantidadVisitas < 1 || cantidadVisitas > 100) {
            throw new ValidacionException("La cantidad de visitas debe estar entre 1 y 100.");
        }
        this.cantidadVisitas = cantidadVisitas;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        if (estado == null || estado.trim().isEmpty()) {
            throw new ValidacionException("El estado de la orden es obligatorio.");
        }
        String normalizado = estado.trim().toUpperCase();
        if (!normalizado.equals("PENDIENTE")
                && !normalizado.equals("EN PROCESO")
                && !normalizado.equals("FINALIZADA")) {
            throw new ValidacionException("Estado inválido. Debe ser PENDIENTE, EN PROCESO o FINALIZADA.");
        }
        this.estado = normalizado;
    }

    public Contratante getContratante() {
        return contratante;
    }

    public void setContratante(Contratante contratante) {
        if (contratante == null) {
            throw new ValidacionException("Debe asociar un contratante válido.");
        }
        this.contratante = contratante;
    }

    public abstract String getTipo();

    public abstract double calcularValor();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrdenLimpieza)) return false;
        OrdenLimpieza that = (OrdenLimpieza) o;
        return Objects.equals(codigo, that.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }
}
