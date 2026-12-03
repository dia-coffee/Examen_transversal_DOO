package dao;

import model.OrdenLimpieza;
import java.util.List;

public interface OrdenLimpiezaDAO {
    List<OrdenLimpieza> listar();
    OrdenLimpieza buscarPorCodigo(String codigo);
    int contarPorContratante(String codigoContratante);
    void guardar(OrdenLimpieza orden);
    void actualizar(OrdenLimpieza orden);
    void eliminar(String codigo);
}
