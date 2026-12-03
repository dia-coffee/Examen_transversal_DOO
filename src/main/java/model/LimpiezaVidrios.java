package model;

public class LimpiezaVidrios extends OrdenLimpieza {

    private int metrosCuadrados;
    private String acceso;

    public LimpiezaVidrios(String codigo, String descripcion, int cantidadVisitas,
                           Contratante contratante, int metrosCuadrados, String acceso) {
        this(codigo, descripcion, cantidadVisitas, "PENDIENTE", contratante, metrosCuadrados, acceso);
    }

    public LimpiezaVidrios(String codigo, String descripcion, int cantidadVisitas, String estado,
                           Contratante contratante, int metrosCuadrados, String acceso) {
        super(codigo, descripcion, cantidadVisitas, estado, contratante);
        setMetrosCuadrados(metrosCuadrados);
        setAcceso(acceso);
    }

    public int getMetrosCuadrados() {
        return metrosCuadrados;
    }

    public void setMetrosCuadrados(int metrosCuadrados) {
        if (metrosCuadrados < 1 || metrosCuadrados > 500) {
            throw new ValidacionException("Los metros cuadrados deben estar entre 1 y 500 m².");
        }
        this.metrosCuadrados = metrosCuadrados;
    }

    public String getAcceso() {
        return acceso;
    }

    public void setAcceso(String acceso) {
        if (acceso == null || acceso.trim().isEmpty()) {
            throw new ValidacionException("El tipo de acceso es obligatorio (NORMAL o ESPECIAL).");
        }
        String normalizado = acceso.trim().toUpperCase();
        if (!normalizado.equals("NORMAL") && !normalizado.equals("ESPECIAL")) {
            throw new ValidacionException("Acceso inválido. Debe ser NORMAL o ESPECIAL.");
        }
        this.acceso = normalizado;
    }

    @Override
    public String getTipo() {
        return "VIDRIOS";
    }

    @Override
    public double calcularValor() {
        double tarifa = "ESPECIAL".equals(acceso) ? 150.0 : 50.0;
        return getCantidadVisitas() * metrosCuadrados * tarifa;
    }

    @Override
    public String obtenerResumen() {
        return String.format(
                "[%s] LIMPIEZA DE VIDRIOS | Contratante: %s (%s) | Visitas: %d | Superficie: %d m² | Acceso: %s | Estado: %s | Valor: $%,.0f | Desc: %s",
                getCodigo(),
                getContratante().getNombre(),
                getContratante().getCodigo(),
                getCantidadVisitas(),
                metrosCuadrados,
                acceso,
                getEstado(),
                calcularValor(),
                getDescripcion()
        );
    }
}