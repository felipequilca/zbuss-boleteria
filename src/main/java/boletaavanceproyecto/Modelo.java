package boletaavanceproyecto;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Todas las clases del modelo juntas en un solo archivo:
 * ZbussException, Persona/Cliente, Usuario/Administrador/Vendedor, Bus, Ruta y Boleto.
 */
public final class Modelo {

    private Modelo() { }

    /* ===================== ERROR DE NEGOCIO ===================== */

    /** Error de negocio o de validación (dato inválido, asiento ocupado, etc.). */
    public static class ZbussException extends Exception {
        private static final long serialVersionUID = 1L;

        public ZbussException(String mensaje) {
            super(mensaje);
        }
    }

    /* ===================== PERSONAS ===================== */

    /** Datos comunes de una persona. */
    public abstract static class Persona {
        protected String nombre;
        protected String apellido;
        protected String dni;
        protected String telefono;

        protected Persona(String nombre, String apellido, String dni, String telefono) {
            this.nombre = nombre;
            this.apellido = apellido;
            this.dni = dni;
            this.telefono = telefono;
        }

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getApellido() { return apellido; }
        public void setApellido(String apellido) { this.apellido = apellido; }
        public String getDni() { return dni; }
        public void setDni(String dni) { this.dni = dni; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }

        public String getNombreCompleto() {
            return nombre + " " + apellido;
        }

        public abstract String getTipo();
    }

    /** Pasajero que compra boletos. Acumula el total gastado. */
    public static class Cliente extends Persona {
        private final int id;
        private double totalGastado;

        public Cliente(int id, String nombre, String apellido, String dni, String telefono) {
            super(nombre, apellido, dni, telefono);
            this.id = id;
        }

        public int getId() { return id; }
        public double getTotalGastado() { return totalGastado; }

        public void sumarGasto(double monto) {
            totalGastado += monto;
        }

        public void restarGasto(double monto) {
            totalGastado = Math.max(0, totalGastado - monto);
        }

        @Override
        public String getTipo() {
            return "CLIENTE";
        }

        @Override
        public String toString() {
            return getNombreCompleto() + " (DNI " + dni + ")";
        }

        /** Valida los datos de un cliente. */
        public static void validar(String nombre, String apellido, String dni, String telefono)
                throws ZbussException {
            if (nombre == null || nombre.isBlank()) {
                throw new ZbussException("El nombre es obligatorio.");
            }
            if (apellido == null || apellido.isBlank()) {
                throw new ZbussException("El apellido es obligatorio.");
            }
            if (dni == null || !dni.matches("\\d{8}")) {
                throw new ZbussException("El DNI debe tener exactamente 8 dígitos.");
            }
            if (telefono != null && !telefono.isBlank() && !telefono.matches("\\d{9}")) {
                throw new ZbussException("El teléfono debe tener 9 dígitos (o dejarlo vacío).");
            }
        }
    }

    /* ===================== USUARIOS ===================== */

    /** Quien opera el sistema. Valida la clave y obliga a definir su menú. */
    public abstract static class Usuario {
        private final String nombreUsuario;
        private final String claveHash;

        protected Usuario(String nombreUsuario, String claveHash) {
            this.nombreUsuario = nombreUsuario;
            this.claveHash = claveHash;
        }

        public String getNombreUsuario() { return nombreUsuario; }

        public boolean validarClave(String clave) {
            return claveHash.equals(hash(clave));
        }

        /** La clave nunca se guarda en texto plano: se guarda su hash SHA-256. */
        public static String hash(String clave) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] bytes = md.digest(clave.getBytes(StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                for (byte b : bytes) {
                    sb.append(String.format("%02x", b));
                }
                return sb.toString();
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 no disponible", e);
            }
        }

        public abstract String getRol();

        /** Opciones (pestañas) que puede usar este tipo de usuario. */
        public abstract String[] mostrarMenu();
    }

    /** Usuario con todos los permisos (por ahora ve las mismas pestañas que el vendedor). */
    public static class Administrador extends Usuario {
        public Administrador(String nombreUsuario, String claveHash) {
            super(nombreUsuario, claveHash);
        }

        @Override
        public String getRol() {
            return "ADMINISTRADOR";
        }

        @Override
        public String[] mostrarMenu() {
            return new String[]{"Clientes", "Vender boleto", "Boletos"};
        }
    }

    /** Registra clientes, vende y cancela boletos. */
    public static class Vendedor extends Usuario {
        public Vendedor(String nombreUsuario, String claveHash) {
            super(nombreUsuario, claveHash);
        }

        @Override
        public String getRol() {
            return "VENDEDOR";
        }

        @Override
        public String[] mostrarMenu() {
            return new String[]{"Clientes", "Vender boleto", "Boletos"};
        }
    }

    /* ===================== BUS Y RUTA ===================== */

    /** Unidad de transporte (sus asientos son los números del 1 a la capacidad). */
    public static class Bus {
        private final int id;
        private final String placa;
        private final int capacidad;

        public Bus(int id, String placa, int capacidad) {
            this.id = id;
            this.placa = placa;
            this.capacidad = capacidad;
        }

        public int getId() { return id; }
        public String getPlaca() { return placa; }
        public int getCapacidad() { return capacidad; }

        @Override
        public String toString() {
            return placa + " (" + capacidad + " asientos)";
        }
    }

    /** Ruta con origen, destino, precio y el bus que la realiza. */
    public static class Ruta {
        private final int id;
        private String origen;
        private String destino;
        private double precio;
        private Bus bus;

        public Ruta(int id, String origen, String destino, double precio, Bus bus) {
            this.id = id;
            this.origen = origen;
            this.destino = destino;
            this.precio = precio;
            this.bus = bus;
        }

        public int getId() { return id; }
        public String getOrigen() { return origen; }
        public String getDestino() { return destino; }
        public double getPrecio() { return precio; }
        public Bus getBus() { return bus; }

        @Override
        public String toString() {
            return origen + " -> " + destino + "  |  S/ " + String.format(Locale.US, "%.2f", precio);
        }
    }

    /* ===================== BOLETO ===================== */

    /** Une al cliente, la ruta, el asiento y el vendedor. Puede cancelarse. */
    public static class Boleto {
        public static final String EMITIDO = "EMITIDO";
        public static final String CANCELADO = "CANCELADO";

        public static final DateTimeFormatter FECHA =
                DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
        public static final DateTimeFormatter FECHA_HORA =
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        private final int id;
        private final Cliente cliente;
        private final Ruta ruta;
        private final int asiento;
        private final String vendedor;
        private final LocalDate fechaViaje;
        private final String horaViaje;
        private final String metodoPago;
        private final double precioPagado;
        private final LocalDateTime fechaEmision;
        private String estado;

        public Boleto(int id, Cliente cliente, Ruta ruta, int asiento, String vendedor,
                      LocalDate fechaViaje, String horaViaje, String metodoPago,
                      double precioPagado, LocalDateTime fechaEmision, String estado) {
            this.id = id;
            this.cliente = cliente;
            this.ruta = ruta;
            this.asiento = asiento;
            this.vendedor = vendedor;
            this.fechaViaje = fechaViaje;
            this.horaViaje = horaViaje;
            this.metodoPago = metodoPago;
            this.precioPagado = precioPagado;
            this.fechaEmision = fechaEmision;
            this.estado = estado;
        }

        public int getId() { return id; }
        public Cliente getCliente() { return cliente; }
        public Ruta getRuta() { return ruta; }
        public int getAsiento() { return asiento; }
        public String getVendedor() { return vendedor; }
        public LocalDate getFechaViaje() { return fechaViaje; }
        public String getHoraViaje() { return horaViaje; }
        public double getPrecioPagado() { return precioPagado; }
        public LocalDateTime getFechaEmision() { return fechaEmision; }
        public String getEstado() { return estado; }

        public boolean estaVigente() {
            return EMITIDO.equals(estado);
        }

        public void cancelar() {
            estado = CANCELADO;
        }

        /** Texto de la boleta (el precio ya incluye IGV 18%). */
        public String generarBoleta() {
            double subtotal = precioPagado / 1.18;
            double igv = precioPagado - subtotal;
            String doble = "====================================\n";
            String simple = "------------------------------------\n";

            StringBuilder sb = new StringBuilder();
            sb.append(doble);
            sb.append("             ZBUSS SAC\n");
            sb.append(doble);
            sb.append("BOLETA ELECTRONICA NRO ").append(String.format("%06d", id)).append("\n");
            sb.append("RUC: 20602221505\n");
            sb.append("DIR: JR. JULIAN PINEY - LIMA\n");
            sb.append(doble);
            sb.append("Fecha emision: ").append(fechaEmision.format(FECHA_HORA)).append("\n");
            sb.append(simple);
            sb.append("Cliente: ").append(cliente.getNombreCompleto()).append("\n");
            sb.append("DNI    : ").append(cliente.getDni()).append("\n");
            sb.append("Ruta   : ").append(ruta.getOrigen()).append(" -> ").append(ruta.getDestino()).append("\n");
            sb.append("Fecha  : ").append(fechaViaje.format(FECHA)).append("\n");
            sb.append("Hora   : ").append(horaViaje).append("\n");
            sb.append("Bus    : ").append(ruta.getBus().getPlaca()).append("\n");
            sb.append("Asiento: ").append(asiento).append("\n");
            sb.append("Pago   : ").append(metodoPago).append("\n");
            sb.append("Vendedor: ").append(vendedor).append("\n");
            sb.append(simple);
            sb.append(String.format(Locale.US, "Subtotal : S/ %.2f\n", subtotal));
            sb.append(String.format(Locale.US, "IGV 18%%  : S/ %.2f\n", igv));
            sb.append(String.format(Locale.US, "TOTAL    : S/ %.2f\n", precioPagado));
            sb.append(doble);
            if (!estaVigente()) {
                sb.append("*** BOLETO CANCELADO ***\n");
            }
            sb.append("GRACIAS POR SU COMPRA\n");
            sb.append(doble);
            return sb.toString();
        }
    }
}
