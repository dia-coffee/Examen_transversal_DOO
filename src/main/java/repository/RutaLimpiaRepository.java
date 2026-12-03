package repository;

import dao.ContratanteDAO;
import dao.OrdenLimpiezaDAO;
import model.Contratante;
import model.OrdenLimpieza;
import model.ValidacionException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class RutaLimpiaRepository {

    public static final int MAX_ORDENES_POR_CONTRATANTE = 5;

    private final OrdenLimpiezaDAO ordenDAO;
    private final ContratanteDAO contratanteDAO;

    public RutaLimpiaRepository(OrdenLimpiezaDAO ordenDAO, ContratanteDAO contratanteDAO) {
        this.ordenDAO = Objects.requireNonNull(ordenDAO, "OrdenLimpiezaDAO no puede ser nulo.");
        this.contratanteDAO = Objects.requireNonNull(contratanteDAO, "ContratanteDAO no puede ser nulo.");
    }

    public List<Contratante> listarContratantes() {
        return contratanteDAO.listar();
    }

    public Contratante buscarContratante(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new ValidacionException("Debe indicar el código del contratante.");
        }
        return contratanteDAO.buscarPorCodigo(codigo.trim().toUpperCase());
    }

    public void registrarContratante(Contratante contratante) {
        if (contratante == null) {
            throw new ValidacionException("El contratante no puede ser nulo.");
        }
        if (contratanteDAO.buscarPorCodigo(contratante.getCodigo()) != null) {
            throw new ValidacionException("Ya existe un contratante con el código " + contratante.getCodigo() + ".");
        }
        contratanteDAO.guardar(contratante);
    }

    public List<OrdenLimpieza> listarOrdenes() {
        return ordenDAO.listar();
    }

    public void registrarOrden(OrdenLimpieza orden) {
        if (orden == null) {
            throw new ValidacionException("La orden no puede ser nula.");
        }
        if (ordenDAO.buscarPorCodigo(orden.getCodigo()) != null) {
            throw new ValidacionException("Ya existe una orden con el código " + orden.getCodigo() + ".");
        }
        validarLimiteContratanteR2(orden.getContratante());
        ordenDAO.guardar(orden);
    }

    public void actualizarOrden(OrdenLimpieza orden) {
        if (orden == null) {
            throw new ValidacionException("La orden no puede ser nula.");
        }
        OrdenLimpieza existente = ordenDAO.buscarPorCodigo(orden.getCodigo());
        if (existente == null) {
            throw new ValidacionException("No existe la orden " + orden.getCodigo() + " para actualizar.");
        }

        String codigoAnterior = existente.getContratante().getCodigo();
        String codigoNuevo = orden.getContratante().getCodigo();
        if (!codigoAnterior.equalsIgnoreCase(codigoNuevo)) {
            validarLimiteContratanteR2(orden.getContratante());
        }

        ordenDAO.actualizar(orden);
    }

    public void eliminarOrden(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new ValidacionException("Debe indicar el código de la orden a eliminar.");
        }
        ordenDAO.eliminar(codigo.trim().toUpperCase());
    }

    public OrdenLimpieza buscar(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return null;
        }
        return ordenDAO.buscarPorCodigo(codigo.trim().toUpperCase());
    }

    public List<OrdenLimpieza> buscar(String texto, String estado) {
        String filtroTexto = (texto == null) ? "" : texto.trim().toLowerCase();
        String filtroEstado = (estado == null) ? "TODOS" : estado.trim().toUpperCase();

        List<OrdenLimpieza> resultado = new ArrayList<>();
        for (OrdenLimpieza orden : ordenDAO.listar()) {
            boolean coincideEstado = "TODOS".equals(filtroEstado)
                    || filtroEstado.isEmpty()
                    || orden.getEstado().equalsIgnoreCase(filtroEstado);

            boolean coincideTexto = filtroTexto.isEmpty()
                    || orden.getCodigo().toLowerCase().contains(filtroTexto)
                    || orden.getDescripcion().toLowerCase().contains(filtroTexto)
                    || orden.getContratante().getNombre().toLowerCase().contains(filtroTexto)
                    || orden.getContratante().getCodigo().toLowerCase().contains(filtroTexto);

            if (coincideEstado && coincideTexto) {
                resultado.add(orden);
            }
        }
        return resultado;
    }

    public double calcularTotalGeneral() {
        double total = 0.0;
        for (OrdenLimpieza orden : ordenDAO.listar()) {
            total += orden.calcularValor();
        }
        return total;
    }

    private void validarLimiteContratanteR2(Contratante contratante) {
        if (contratante == null) {
            throw new ValidacionException("Debe seleccionar un contratante.");
        }
        if (contratanteDAO.buscarPorCodigo(contratante.getCodigo()) == null) {
            throw new ValidacionException("El contratante " + contratante.getCodigo() + " no existe en la base de datos.");
        }
        int actuales = ordenDAO.contarPorContratante(contratante.getCodigo());
        if (actuales >= MAX_ORDENES_POR_CONTRATANTE) {
            throw new ValidacionException(
                    "Regla R2: El contratante " + contratante.getNombre()
                            + " ya alcanzó el máximo de " + MAX_ORDENES_POR_CONTRATANTE + " solicitudes."
            );
        }
    }
}