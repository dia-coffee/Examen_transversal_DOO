package model;

public class LimpiezaTapices extends OrdenLimpieza {

    private String material;
    private String tratamiento;

    public LimpiezaTapices(String codigo, String descripcion, int cantidadVisitas,
                           Contratante contratante, String material, String tratamiento) {
        this(codigo, descripcion, cantidadVisitas, "PENDIENTE", contratante, material, tratamiento);
    }

    public LimpiezaTapices(String codigo, String descripcion, int cantidadVisitas, String estado,
                           Contratante contratante, String material, String tratamiento) {
        super(codigo, descripcion, cantidadVisitas, estado, contratante);
        setMaterial(material);
        setTratamiento(tratamiento);
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        if (material == null || material.trim().isEmpty()) {
            throw new ValidacionException("El material del tapiz es obligatorio (TELA o CUERO).");
        }
        String normalizado = material.trim().toUpperCase();
        if (!normalizado.equals("TELA") && !normalizado.equals("CUERO")) {
            throw new ValidacionException("Material inválido. Debe ser TELA o CUERO.");
        }
        this.material = normalizado;
    }

    public String getTratamiento() {
        return tratamiento;
    }

    public void setTratamiento(String tratamiento) {
        if (tratamiento == null || tratamiento.trim().isEmpty()) {
            throw new ValidacionException("El tratamiento es obligatorio (NORMAL o PROFUNDO).");
        }
        String normalizado = tratamiento.trim().toUpperCase();
        if (!normalizado.equals("NORMAL") && !normalizado.equals("PROFUNDO")) {
            throw new ValidacionException("Tratamiento inválido. Debe ser NORMAL o PROFUNDO.");
        }
        this.tratamiento = normalizado;
    }

    @Override
    public String getTipo() {
        return "TAPICES";
    }

    @Override
    public double calcularValor() {
        double tarifaMaterial = "CUERO".equals(material) ? 3500.0 : 2000.0;
        double recargoTratamiento = "PROFUNDO".equals(tratamiento) ? 500.0 : 0.0;
        return getCantidadVisitas() * (tarifaMaterial + recargoTratamiento);
    }

    @Override
    public String obtenerResumen() {
        return String.format(
                "[%s] LIMPIEZA DE TAPICES | Contratante: %s (%s) | Visitas: %d | Material: %s | Tratamiento: %s | Estado: %s | Valor: $%,.0f | Desc: %s",
                getCodigo(),
                getContratante().getNombre(),
                getContratante().getCodigo(),
                getCantidadVisitas(),
                material,
                tratamiento,
                getEstado(),
                calcularValor(),
                getDescripcion()
        );
    }
}