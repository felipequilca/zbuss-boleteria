package boletaavanceproyecto;

import boletaavanceproyecto.Modelo.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Todo el acceso a SQL Server: abre la conexión JDBC y guarda/lee los datos. */
public class BaseDatos {
    private final String url;
    private final String usuario;
    private final String clave;

    public BaseDatos() {
        this.url = "jdbc:sqlserver://ZZBUSZZ.mssql.somee.com:1433;"
                + "databaseName=ZZBUSZZ;encrypt=true;trustServerCertificate=true";
        this.usuario = "TU_USUARIO";
        this.clave = "TU_CLAVE";
    }

    /* ---------- Apoyo ---------- */

    private Connection abrir() throws ZbussException {
        try {
            return DriverManager.getConnection(url, usuario, clave);
        } catch (SQLException e) {
            throw new ZbussException("No se pudo conectar a SQL Server.\n\n" + e.getMessage()
                    + "\n\nRevisa la URL, el usuario y la clave en BaseDatos.java y tu conexión a internet.");
        }
    }

    /** Convierte el error de SQL Server en un mensaje fácil de entender. */
    private ZbussException traducir(SQLException e, String msgDuplicado) {
        int codigo = e.getErrorCode();
        if (codigo == 2601 || codigo == 2627) { // dato único repetido
            return new ZbussException(msgDuplicado == null ? "Ya existe un registro con esos datos." : msgDuplicado);
        }
        if (codigo == 547) { // relacionado con otros datos
            return new ZbussException("No se puede completar: el registro está relacionado con otros datos.");
        }
        return new ZbussException("Error de base de datos: " + e.getMessage());
    }

    /** Código (id) que SQL Server le puso al registro recién insertado. */
    private int leerCodigoGenerado(PreparedStatement ps) throws SQLException, ZbussException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new ZbussException("La base de datos no devolvió el código generado.");
    }

    private void ponerTelefono(PreparedStatement ps, int posicion, String telefono) throws SQLException {
        if (telefono == null || telefono.isBlank()) {
            ps.setNull(posicion, Types.VARCHAR);
        } else {
            ps.setString(posicion, telefono);
        }
    }

    private BigDecimal dinero(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP);
    }

    /* ---------- Leer datos al iniciar ---------- */

    public List<Usuario> cargarUsuarios() throws ZbussException {
        List<Usuario> lista = new ArrayList<>();
        try (Connection c = abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT nombre_usuario, clave_hash, rol FROM USUARIO ORDER BY id")) {
            while (rs.next()) {
                String nombre = rs.getString("nombre_usuario");
                String hash = rs.getString("clave_hash").trim();
                if (rs.getString("rol").equals("ADMINISTRADOR")) {
                    lista.add(new Administrador(nombre, hash));
                } else {
                    lista.add(new Vendedor(nombre, hash));
                }
            }
        } catch (SQLException e) {
            throw traducir(e, null);
        }
        return lista;
    }

    public List<Bus> cargarBuses() throws ZbussException {
        List<Bus> lista = new ArrayList<>();
        try (Connection c = abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, placa, capacidad FROM BUS ORDER BY id")) {
            while (rs.next()) {
                lista.add(new Bus(rs.getInt("id"), rs.getString("placa").trim(), rs.getInt("capacidad")));
            }
        } catch (SQLException e) {
            throw traducir(e, null);
        }
        return lista;
    }

    public List<Cliente> cargarClientes() throws ZbussException {
        List<Cliente> lista = new ArrayList<>();
        try (Connection c = abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nombres, apellidos, dni, telefono FROM CLIENTE ORDER BY id")) {
            while (rs.next()) {
                String telefono = rs.getString("telefono");
                if (telefono == null) {
                    telefono = "";
                }
                lista.add(new Cliente(rs.getInt("id"), rs.getString("nombres"), rs.getString("apellidos"),
                        rs.getString("dni").trim(), telefono.trim()));
            }
        } catch (SQLException e) {
            throw traducir(e, null);
        }
        return lista;
    }

    public List<Ruta> cargarRutas(List<Bus> buses) throws ZbussException {
        List<Ruta> lista = new ArrayList<>();
        try (Connection c = abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, origen, destino, precio, id_bus FROM RUTA ORDER BY id")) {
            while (rs.next()) {
                Bus bus = null;
                for (Bus b : buses) {
                    if (b.getId() == rs.getInt("id_bus")) {
                        bus = b;
                    }
                }
                if (bus != null) {
                    lista.add(new Ruta(rs.getInt("id"), rs.getString("origen"), rs.getString("destino"),
                            rs.getDouble("precio"), bus));
                }
            }
        } catch (SQLException e) {
            throw traducir(e, null);
        }
        return lista;
    }

    public List<Boleto> cargarBoletos(List<Cliente> clientes, List<Ruta> rutas) throws ZbussException {
        String sql = "SELECT b.id, b.id_cliente, b.id_ruta, u.nombre_usuario, b.asiento, b.fecha_viaje, "
                + "b.hora_viaje, b.metodo_pago, b.precio_pagado, "
                + "b.fecha_emision, b.estado "
                + "FROM BOLETO b INNER JOIN USUARIO u ON u.id = b.id_usuario ORDER BY b.id";
        List<Boleto> lista = new ArrayList<>();
        try (Connection c = abrir(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Cliente cliente = null;
                for (Cliente x : clientes) {
                    if (x.getId() == rs.getInt("id_cliente")) {
                        cliente = x;
                    }
                }
                Ruta ruta = null;
                for (Ruta x : rutas) {
                    if (x.getId() == rs.getInt("id_ruta")) {
                        ruta = x;
                    }
                }
                if (cliente != null && ruta != null) {
                    lista.add(new Boleto(rs.getInt("id"), cliente, ruta, rs.getInt("asiento"),
                            rs.getString("nombre_usuario"), rs.getDate("fecha_viaje").toLocalDate(),
                            rs.getString("hora_viaje").trim(), rs.getString("metodo_pago").trim(),
                            rs.getDouble("precio_pagado"),
                            rs.getTimestamp("fecha_emision").toLocalDateTime(), rs.getString("estado").trim()));
                }
            }
        } catch (SQLException e) {
            throw traducir(e, null);
        }
        return lista;
    }

    /* ---------- Clientes ---------- */

    /** Devuelve el código que genera la base de datos. */
    public int insertarCliente(String nombre, String apellido, String dni, String telefono)
            throws ZbussException {
        String sql = "INSERT INTO CLIENTE (nombres, apellidos, dni, telefono) VALUES (?, ?, ?, ?)";
        try (Connection c = abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setString(2, apellido);
            ps.setString(3, dni);
            ponerTelefono(ps, 4, telefono);
            ps.executeUpdate();
            return leerCodigoGenerado(ps);
        } catch (SQLException e) {
            throw traducir(e, "Ya existe un cliente con ese DNI.");
        }
    }

    public void actualizarCliente(int id, String nombre, String apellido, String dni, String telefono)
            throws ZbussException {
        String sql = "UPDATE CLIENTE SET nombres = ?, apellidos = ?, dni = ?, telefono = ? WHERE id = ?";
        try (Connection c = abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setString(2, apellido);
            ps.setString(3, dni);
            ponerTelefono(ps, 4, telefono);
            ps.setInt(5, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traducir(e, "Ya existe otro cliente con ese DNI.");
        }
    }

    public void eliminarCliente(int id) throws ZbussException {
        try (Connection c = abrir(); PreparedStatement ps = c.prepareStatement("DELETE FROM CLIENTE WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traducir(e, null);
        }
    }

    /* ---------- Boletos ---------- */

    public int insertarBoleto(int idCliente, int idRuta, String vendedor, int asiento,
                              LocalDate fechaViaje, String horaViaje, String metodoPago,
                              double precio, LocalDateTime fechaEmision)
            throws ZbussException {
        String sql = "INSERT INTO BOLETO (id_cliente, id_ruta, id_usuario, asiento, fecha_viaje, "
                + "hora_viaje, metodo_pago, precio_pagado, fecha_emision, estado) "
                + "VALUES (?, ?, (SELECT id FROM USUARIO WHERE nombre_usuario = ?), ?, ?, ?, ?, ?, ?, 'EMITIDO')";
        try (Connection c = abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idCliente);
            ps.setInt(2, idRuta);
            ps.setString(3, vendedor);
            ps.setInt(4, asiento);
            ps.setDate(5, Date.valueOf(fechaViaje));
            ps.setString(6, horaViaje);
            ps.setString(7, metodoPago);
            ps.setBigDecimal(8, dinero(precio));
            ps.setTimestamp(9, Timestamp.valueOf(fechaEmision.withNano(0)));
            ps.executeUpdate();
            return leerCodigoGenerado(ps);
        } catch (SQLException e) {
            throw traducir(e, "El asiento " + asiento + " ya está ocupado para ese viaje.");
        }
    }

    public void cancelarBoleto(int id) throws ZbussException {
        String sql = "UPDATE BOLETO SET estado = 'CANCELADO' WHERE id = ?";
        try (Connection c = abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traducir(e, null);
        }
    }
}
