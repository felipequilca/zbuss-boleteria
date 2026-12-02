package boletaavanceproyecto;

import boletaavanceproyecto.Modelo.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lógica del sistema de boletería: usuarios, clientes, rutas y boletos.
 * Los datos viven en la base de datos (BaseDatos) y se guardan también en listas
 * en memoria para mostrarlos rápido en las pantallas.
 */
public class Sistema {
    public static final String[] HORARIOS = {
        "06:00 AM", "08:00 AM", "10:00 AM", "12:00 PM", "02:00 PM",
        "04:00 PM", "06:00 PM", "08:00 PM", "10:00 PM", "11:59 PM"
    };
    public static final String[] METODOS_PAGO = {"EFECTIVO", "YAPE", "TARJETA"};

    private final BaseDatos db;
    private final List<Usuario> usuarios;
    private final List<Bus> buses;
    private final List<Cliente> clientes;
    private final List<Ruta> rutas;
    private final List<Boleto> boletos;

    /** Carga todos los datos desde la base de datos. */
    public Sistema(BaseDatos db) throws ZbussException {
        this.db = db;
        usuarios = db.cargarUsuarios();
        buses = db.cargarBuses();
        clientes = db.cargarClientes();
        rutas = db.cargarRutas(buses);
        boletos = db.cargarBoletos(clientes, rutas);
        for (Boleto b : boletos) {
            if (b.estaVigente()) {
                b.getCliente().sumarGasto(b.getPrecioPagado());
            }
        }
    }

    /* ===================== ACCESO ===================== */

    /** Devuelve el usuario si los datos son correctos, o null si no. */
    public Usuario login(String nombreUsuario, String clave) {
        for (Usuario u : usuarios) {
            if (u.getNombreUsuario().equals(nombreUsuario.trim()) && u.validarClave(clave)) {
                return u;
            }
        }
        return null;
    }

    /* ===================== CLIENTES ===================== */

    public List<Cliente> getClientes() {
        return clientes;
    }

    public Cliente buscarClientePorDni(String dni) {
        for (Cliente c : clientes) {
            if (c.getDni().equals(dni.trim())) {
                return c;
            }
        }
        return null;
    }

    private Cliente buscarClientePorId(int id) {
        for (Cliente c : clientes) {
            if (c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    public Cliente registrarCliente(String nombre, String apellido, String dni, String telefono)
            throws ZbussException {
        nombre = limpiar(nombre);
        apellido = limpiar(apellido);
        dni = limpiar(dni);
        telefono = limpiar(telefono);
        Cliente.validar(nombre, apellido, dni, telefono);
        if (buscarClientePorDni(dni) != null) {
            throw new ZbussException("Ya existe un cliente con ese DNI.");
        }
        int id = db.insertarCliente(nombre, apellido, dni, telefono);
        Cliente c = new Cliente(id, nombre, apellido, dni, telefono);
        clientes.add(c);
        return c;
    }

    public void actualizarCliente(int id, String nombre, String apellido, String dni, String telefono)
            throws ZbussException {
        Cliente c = buscarClientePorId(id);
        if (c == null) {
            throw new ZbussException("El cliente no existe.");
        }
        nombre = limpiar(nombre);
        apellido = limpiar(apellido);
        dni = limpiar(dni);
        telefono = limpiar(telefono);
        Cliente.validar(nombre, apellido, dni, telefono);
        Cliente otro = buscarClientePorDni(dni);
        if (otro != null && otro.getId() != id) {
            throw new ZbussException("Ya existe otro cliente con ese DNI.");
        }
        db.actualizarCliente(id, nombre, apellido, dni, telefono);
        c.setNombre(nombre);
        c.setApellido(apellido);
        c.setDni(dni);
        c.setTelefono(telefono);
    }

    public void eliminarCliente(int id) throws ZbussException {
        Cliente c = buscarClientePorId(id);
        if (c == null) {
            throw new ZbussException("El cliente no existe.");
        }
        for (Boleto b : boletos) {
            if (b.getCliente() == c) {
                throw new ZbussException("No se puede eliminar: el cliente tiene boletos registrados.");
            }
        }
        db.eliminarCliente(id);
        clientes.remove(c);
    }

    /* ===================== RUTAS ===================== */

    public List<Ruta> getRutas() {
        return rutas;
    }

    /* ===================== BOLETOS ===================== */

    public List<Boleto> getBoletos() {
        return boletos;
    }

    private Boleto buscarBoleto(int id) {
        for (Boleto b : boletos) {
            if (b.getId() == id) {
                return b;
            }
        }
        return null;
    }

    public Set<Integer> asientosOcupados(Ruta ruta, LocalDate fecha, String hora) {
        Set<Integer> ocupados = new HashSet<>();
        for (Boleto b : boletos) {
            if (b.estaVigente() && b.getRuta().getId() == ruta.getId()
                    && b.getFechaViaje().equals(fecha) && b.getHoraViaje().equals(hora)) {
                ocupados.add(b.getAsiento());
            }
        }
        return ocupados;
    }

    public Boleto venderBoleto(Cliente cliente, Ruta ruta, LocalDate fecha, String hora, int asiento,
                               String metodoPago, Usuario vendedor)
            throws ZbussException {
        if (cliente == null) {
            throw new ZbussException("Selecciona un cliente.");
        }
        if (ruta == null) {
            throw new ZbussException("Selecciona una ruta.");
        }
        if (fecha == null || fecha.isBefore(LocalDate.now())) {
            throw new ZbussException("La fecha de viaje no puede ser anterior a hoy.");
        }
        if (hora == null || hora.isBlank()) {
            throw new ZbussException("Selecciona un horario.");
        }
        if (asiento < 1 || asiento > ruta.getBus().getCapacidad()) {
            throw new ZbussException("El asiento debe estar entre 1 y " + ruta.getBus().getCapacidad() + ".");
        }
        if (asientosOcupados(ruta, fecha, hora).contains(asiento)) {
            throw new ZbussException("El asiento " + asiento + " ya está ocupado para ese viaje.");
        }

        double precio = ruta.getPrecio();
        LocalDateTime emision = LocalDateTime.now().withNano(0);
        int id = db.insertarBoleto(cliente.getId(), ruta.getId(), vendedor.getNombreUsuario(),
                asiento, fecha, hora, metodoPago, precio, emision);
        Boleto b = new Boleto(id, cliente, ruta, asiento, vendedor.getNombreUsuario(), fecha, hora,
                metodoPago, precio, emision, Boleto.EMITIDO);
        boletos.add(b);
        cliente.sumarGasto(precio);
        return b;
    }

    public void cancelarBoleto(int id) throws ZbussException {
        Boleto b = buscarBoleto(id);
        if (b == null) {
            throw new ZbussException("No existe el boleto " + id + ".");
        }
        if (!b.estaVigente()) {
            throw new ZbussException("Ese boleto ya estaba cancelado.");
        }
        db.cancelarBoleto(id);
        b.cancelar();
        b.getCliente().restarGasto(b.getPrecioPagado());
    }

    private static String limpiar(String texto) {
        return texto == null ? "" : texto.trim();
    }
}
