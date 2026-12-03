package dao;

import database.ConexionMySQL;
import model.Contratante;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ContratanteMySQLDAO implements ContratanteDAO {

    @Override
    public List<Contratante> listar() {
        List<Contratante> lista = new ArrayList<>();
        String sql = "SELECT CODIGO, NOMBRE, CORREO FROM CONTRATANTE ORDER BY NOMBRE";

        try (Connection con = ConexionMySQL.abrir();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(new Contratante(
                        rs.getString("CODIGO"),
                        rs.getString("NOMBRE"),
                        rs.getString("CORREO")
                ));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar los contratantes desde MySQL.", e);
        }
    }

    @Override
    public Contratante buscarPorCodigo(String codigo) {
        String sql = "SELECT CODIGO, NOMBRE, CORREO FROM CONTRATANTE WHERE CODIGO = ?";

        try (Connection con = ConexionMySQL.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Contratante(
                            rs.getString("CODIGO"),
                            rs.getString("NOMBRE"),
                            rs.getString("CORREO")
                    );
                }
                return null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el contratante " + codigo + ".", e);
        }
    }

    @Override
    public void guardar(Contratante contratante) {
        String sql = "INSERT INTO CONTRATANTE (CODIGO, NOMBRE, CORREO) VALUES (?, ?, ?)";

        try (Connection con = ConexionMySQL.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, contratante.getCodigo());
            ps.setString(2, contratante.getNombre());
            ps.setString(3, contratante.getCorreo());

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No se pudo registrar el contratante.");
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new PersistenciaException("Ya existe un contratante con ese código o correo registrado.", e);
            }
            throw new PersistenciaException("Error al guardar el contratante en MySQL.", e);
        }
    }
}