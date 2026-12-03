package dao;

import model.Contratante;
import java.util.List;

public interface ContratanteDAO {
    List<Contratante> listar();
    Contratante buscarPorCodigo(String codigo);
    void guardar(Contratante contratante);
}

