package dao;

import database.ConexionMySQL;
import model.Contratante;
import model.LimpiezaTapices;
import model.LimpiezaVidrios;
import model.OrdenLimpieza;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OrdenLimpiezaMySQLDAO implements OrdenLimpiezaDAO {

    private static final String SELECT_BASE = """
            SELECT o.CODIGO, o.TIPO, o.DESCRIPCION, o.CANTIDAD_VISITAS, o.ESTADO,
                   c.CODIGO AS CONTRATANTE_CODIGO, c.NOMBRE AS CONTRATANTE_NOMBRE, c.CORREO AS CONTRATANTE_CORREO,
                   v.METROS_CUADRADOS, v.ACCESO,
                   t.MATERIAL, t.TRATAMIENTO
            FROM ORDEN_LIMPIEZA o
            INNER JOIN CONTRATANTE c ON o.CONTRATANTE_CODIGO = c.CODIGO
            LEFT JOIN LIMPIEZA_VIDRIOS v ON o.CODIGO = v.ORDEN_CODIGO
            LEFT JOIN LIMPIEZA_TAPICES t ON o.CODIGO = t.ORDEN_CODIGO
            """;

    @Override
    public List<OrdenLimpieza> listar() {
        List<OrdenLimpieza> ordenes = new ArrayList<>();
        String sql = SELECT_BASE + " ORDER BY o.CODIGO";

        try (Connection con = ConexionMySQL.abrir();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                ordenes.add(mapearOrden(rs));
            }
            return ordenes;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar las órdenes de limpieza desde MySQL.", e);
        }
    }

    @Override
    public OrdenLimpieza buscarPorCodigo(String codigo) {
        String sql = SELECT_BASE + " WHERE o.CODIGO = ?";

        try (Connection con = ConexionMySQL.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, codigo.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearOrden(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar la orden " + codigo + " en MySQL.", e);
        }
    }

    @Override
    public int contarPorContratante(String codigoContratante) {
        String sql = "SELECT COUNT(*) FROM ORDEN_LIMPIEZA WHERE CONTRATANTE_CODIGO = ?";

        try (Connection con = ConexionMySQL.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, codigoContratante.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al contar las órdenes del contratante " + codigoContratante + ".", e);
        }
    }

    @Override
    public void guardar(OrdenLimpieza orden) {
        String sqlPadre = """
                INSERT INTO ORDEN_LIMPIEZA (CODIGO, TIPO, DESCRIPCION, CANTIDAD_VISITAS, ESTADO, CONTRATANTE_CODIGO)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        String sqlVidrios = "INSERT INTO LIMPIEZA_VIDRIOS (ORDEN_CODIGO, METROS_CUADRADOS, ACCESO) VALUES (?, ?, ?)";
        String sqlTapices = "INSERT INTO LIMPIEZA_TAPICES (ORDEN_CODIGO, MATERIAL, TRATAMIENTO) VALUES (?, ?, ?)";

        Connection con = null;
        try {
            con = ConexionMySQL.abrir();
            con.setAutoCommit(false);

            try (PreparedStatement psPadre = con.prepareStatement(sqlPadre)) {
                psPadre.setString(1, orden.getCodigo());
                psPadre.setString(2, orden.getTipo());
                psPadre.setString(3, orden.getDescripcion());
                psPadre.setInt(4, orden.getCantidadVisitas());
                psPadre.setString(5, orden.getEstado());
                psPadre.setString(6, orden.getContratante().getCodigo());

                if (psPadre.executeUpdate() == 0) {
                    throw new PersistenciaException("No se insertó ninguna fila en ORDEN_LIMPIEZA.");
                }
            }

            if (orden instanceof LimpiezaVidrios vidrios) {
                try (PreparedStatement psHija = con.prepareStatement(sqlVidrios)) {
                    psHija.setString(1, vidrios.getCodigo());
                    psHija.setInt(2, vidrios.getMetrosCuadrados());
                    psHija.setString(3, vidrios.getAcceso());

                    if (psHija.executeUpdate() == 0) {
                        throw new PersistenciaException("No se insertó ninguna fila en LIMPIEZA_VIDRIOS.");
                    }
                }
            } else if (orden instanceof LimpiezaTapices tapices) {
                try (PreparedStatement psHija = con.prepareStatement(sqlTapices)) {
                    psHija.setString(1, tapices.getCodigo());
                    psHija.setString(2, tapices.getMaterial());
                    psHija.setString(3, tapices.getTratamiento());

                    if (psHija.executeUpdate() == 0) {
                        throw new PersistenciaException("No se insertó ninguna fila en LIMPIEZA_TAPICES.");
                    }
                }
            }

            con.commit();
        } catch (SQLException e) {
            hacerRollback(con);
            if (e.getErrorCode() == 1062) {
                throw new PersistenciaException("Ya existe una orden registrada con el código " + orden.getCodigo() + ".", e);
            }
            throw new PersistenciaException("Error transaccional al guardar la orden " + orden.getCodigo() + ".", e);
        } catch (RuntimeException e) {
            hacerRollback(con);
            throw e;
        } finally {
            restaurarYCerrar(con);
        }
    }

    @Override
    public void actualizar(OrdenLimpieza orden) {
        String sqlPadre = """
                UPDATE ORDEN_LIMPIEZA
                SET DESCRIPCION = ?, CANTIDAD_VISITAS = ?, ESTADO = ?, CONTRATANTE_CODIGO = ?
                WHERE CODIGO = ?
                """;
        String sqlVidrios = "UPDATE LIMPIEZA_VIDRIOS SET METROS_CUADRADOS = ?, ACCESO = ? WHERE ORDEN_CODIGO = ?";
        String sqlTapices = "UPDATE LIMPIEZA_TAPICES SET MATERIAL = ?, TRATAMIENTO = ? WHERE ORDEN_CODIGO = ?";

        Connection con = null;
        try {
            con = ConexionMySQL.abrir();
            con.setAutoCommit(false);

            try (PreparedStatement psPadre = con.prepareStatement(sqlPadre)) {
                psPadre.setString(1, orden.getDescripcion());
                psPadre.setInt(2, orden.getCantidadVisitas());
                psPadre.setString(3, orden.getEstado());
                psPadre.setString(4, orden.getContratante().getCodigo());
                psPadre.setString(5, orden.getCodigo());

                if (psPadre.executeUpdate() == 0) {
                    throw new PersistenciaException("No se encontró la orden " + orden.getCodigo() + " para actualizar.");
                }
            }

            if (orden instanceof LimpiezaVidrios vidrios) {
                try (PreparedStatement psHija = con.prepareStatement(sqlVidrios)) {
                    psHija.setInt(1, vidrios.getMetrosCuadrados());
                    psHija.setString(2, vidrios.getAcceso());
                    psHija.setString(3, vidrios.getCodigo());

                    if (psHija.executeUpdate() == 0) {
                        throw new PersistenciaException("No se actualizó el detalle en LIMPIEZA_VIDRIOS.");
                    }
                }
            } else if (orden instanceof LimpiezaTapices tapices) {
                try (PreparedStatement psHija = con.prepareStatement(sqlTapices)) {
                    psHija.setString(1, tapices.getMaterial());
                    psHija.setString(2, tapices.getTratamiento());
                    psHija.setString(3, tapices.getCodigo());

                    if (psHija.executeUpdate() == 0) {
                        throw new PersistenciaException("No se actualizó el detalle en LIMPIEZA_TAPICES.");
                    }
                }
            }

            con.commit();
        } catch (SQLException e) {
            hacerRollback(con);
            throw new PersistenciaException("Error transaccional al actualizar la orden " + orden.getCodigo() + ".", e);
        } catch (RuntimeException e) {
            hacerRollback(con);
            throw e;
        } finally {
            restaurarYCerrar(con);
        }
    }

    @Override
    public void eliminar(String codigo) {
        String codigoNorm = codigo.trim().toUpperCase();
        String sqlDelVidrios = "DELETE FROM LIMPIEZA_VIDRIOS WHERE ORDEN_CODIGO = ?";
        String sqlDelTapices = "DELETE FROM LIMPIEZA_TAPICES WHERE ORDEN_CODIGO = ?";
        String sqlDelPadre = "DELETE FROM ORDEN_LIMPIEZA WHERE CODIGO = ?";

        Connection con = null;
        try {
            con = ConexionMySQL.abrir();
            con.setAutoCommit(false);

            try (PreparedStatement psV = con.prepareStatement(sqlDelVidrios)) {
                psV.setString(1, codigoNorm);
                psV.executeUpdate();
            }

            try (PreparedStatement psT = con.prepareStatement(sqlDelTapices)) {
                psT.setString(1, codigoNorm);
                psT.executeUpdate();
            }

            try (PreparedStatement psPadre = con.prepareStatement(sqlDelPadre)) {
                psPadre.setString(1, codigoNorm);
                if (psPadre.executeUpdate() == 0) {
                    throw new PersistenciaException("No se encontró la orden " + codigoNorm + " para eliminar.");
                }
            }

            con.commit();
        } catch (SQLException e) {
            hacerRollback(con);
            throw new PersistenciaException("Error transaccional al eliminar la orden " + codigoNorm + ".", e);
        } catch (RuntimeException e) {
            hacerRollback(con);
            throw e;
        } finally {
            restaurarYCerrar(con);
        }
    }

    private OrdenLimpieza mapearOrden(ResultSet rs) throws SQLException {
        Contratante contratante = new Contratante(
                rs.getString("CONTRATANTE_CODIGO"),
                rs.getString("CONTRATANTE_NOMBRE"),
                rs.getString("CONTRATANTE_CORREO")
        );

        String codigo = rs.getString("CODIGO");
        String descripcion = rs.getString("DESCRIPCION");
        int cantidadVisitas = rs.getInt("CANTIDAD_VISITAS");
        String estado = rs.getString("ESTADO");
        String tipo = rs.getString("TIPO").trim().toUpperCase();

        if ("VIDRIOS".equals(tipo)) {
            return new LimpiezaVidrios(
                    codigo,
                    descripcion,
                    cantidadVisitas,
                    estado,
                    contratante,
                    rs.getInt("METROS_CUADRADOS"),
                    rs.getString("ACCESO")
            );
        }

        return new LimpiezaTapices(
                codigo,
                descripcion,
                cantidadVisitas,
                estado,
                contratante,
                rs.getString("MATERIAL"),
                rs.getString("TRATAMIENTO")
        );
    }

    private void hacerRollback(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void restaurarYCerrar(Connection con) {
        if (con != null) {
            try {
                con.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            ConexionMySQL.cerrar(con);
        }
    }
}