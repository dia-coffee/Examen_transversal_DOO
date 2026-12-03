package dao;

import java.util.List;
import model.Contratante;

public interface ContratanteDAO {
    List<Contratante> listar();
    Contratante buscarPorCodigo(String codigo);
    void guardar(Contratante contratante);
}