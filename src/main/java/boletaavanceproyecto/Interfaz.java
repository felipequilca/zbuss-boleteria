package boletaavanceproyecto;

import boletaavanceproyecto.Modelo.*;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;

/**
 * Todas las pantallas del sistema: inicio de sesión y ventana principal con sus pestañas
 * (Clientes, Vender boleto y Boletos).
 * Cada pestaña tiene un método "panelXxx()" que arma la pantalla y otros métodos
 * (agregarCliente, cancelarBoleto, vender...) que se ejecutan al pulsar los botones.
 */
final class Interfaz {
    private static final Color FONDO = new Color(204, 255, 204);
    private static final Color LIBRE = new Color(230, 255, 230);
    private static final Color OCUPADO = new Color(240, 128, 128);
    private static final Color ELEGIDO = new Color(255, 235, 59);

    private final Sistema sistema;
    private Usuario usuario;
    private JTabbedPane tabs;
    private int intentos;

    // ----- Pestaña Clientes
    private DefaultTableModel modeloClientes;
    private JTable tablaClientes;
    private JTextField txtCliCodigo, txtCliNombre, txtCliApellido, txtCliDni, txtCliTelefono, txtCliBuscar;
    private final List<Cliente> clientesMostrados = new ArrayList<>();

    // ----- Pestaña Boletos
    private DefaultTableModel modeloBoletos;
    private JTable tablaBoletos;
    private final List<Boleto> boletosMostrados = new ArrayList<>();

    // ----- Pestaña Vender boleto
    private JTextField txtVenDni, txtVenFecha;
    private JLabel lblVenCliente, lblVenTotal;
    private JComboBox<Ruta> cmbVenRuta;
    private JComboBox<String> cmbVenHora, cmbVenPago;
    private JPanel panelAsientos;
    private Cliente clienteElegido;
    private int asientoElegido;
    private boolean cargandoRutas;
    private final List<JButton> botonesAsiento = new ArrayList<>();
    private final Set<Integer> asientosOcupados = new HashSet<>();

    Interfaz(Sistema sistema) {
        this.sistema = sistema;
    }

    /* ===================== INICIO DE SESIÓN ===================== */

    /** Inicio de sesión con usuario y contraseña (3 intentos). */
    void mostrarLogin() {
        intentos = 3;
        JFrame ventana = new JFrame("ZBUSS SAC - Iniciar sesión");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTextField txtUsuario = new JTextField();
        JPasswordField txtClave = new JPasswordField();

        JLabel titulo = new JLabel("ZBUSS SAC", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 30f));

        JPanel form = new JPanel(new GridLayout(2, 2, 8, 12));
        form.setOpaque(false);
        form.add(new JLabel("Usuario"));
        form.add(txtUsuario);
        form.add(new JLabel("Contraseña"));
        form.add(txtClave);

        JButton btnIngresar = new JButton("INGRESAR");
        btnIngresar.addActionListener(e -> {
            Usuario u = sistema.login(txtUsuario.getText(), new String(txtClave.getPassword()));
            if (u != null) {
                mostrarPrincipal(u);
                ventana.dispose();
                return;
            }
            intentos--;
            txtClave.setText("");
            if (intentos == 0) {
                JOptionPane.showMessageDialog(ventana, "Sistema bloqueado.", "Acceso denegado",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(0);
            }
            aviso(ventana, "Usuario o contraseña incorrectos. Intentos restantes: " + intentos);
        });
        ventana.getRootPane().setDefaultButton(btnIngresar);

        JPanel contenido = new JPanel(new BorderLayout(10, 20));
        contenido.setBackground(FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));
        contenido.add(titulo, BorderLayout.NORTH);
        contenido.add(form, BorderLayout.CENTER);
        contenido.add(btnIngresar, BorderLayout.SOUTH);
        ventana.setContentPane(contenido);

        ventana.setSize(400, 290);
        ventana.setResizable(false);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }

    /* ===================== VENTANA PRINCIPAL ===================== */

    /** Las pestañas dependen del rol del usuario (polimorfismo en mostrarMenu). */
    private void mostrarPrincipal(Usuario u) {
        usuario = u;
        JFrame ventana = new JFrame("ZBUSS SAC - Sistema de boletería");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setSize(1000, 660);
        ventana.setLocationRelativeTo(null);

        JLabel lblUsuario = new JLabel("Usuario: " + u.getNombreUsuario() + "   |   Rol: " + u.getRol());
        JButton btnSalir = new JButton("CERRAR SESIÓN");
        btnSalir.addActionListener(e -> {
            mostrarLogin();
            ventana.dispose();
        });

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(FONDO);
        cabecera.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        cabecera.add(lblUsuario, BorderLayout.WEST);
        cabecera.add(btnSalir, BorderLayout.EAST);

        tabs = new JTabbedPane();
        for (String opcion : u.mostrarMenu()) {
            if (opcion.equals("Clientes")) {
                tabs.addTab(opcion, panelClientes());
            } else if (opcion.equals("Vender boleto")) {
                tabs.addTab(opcion, panelVenta());
            } else if (opcion.equals("Boletos")) {
                tabs.addTab(opcion, panelBoletos());
            }
        }
        // Al cambiar de pestaña se vuelven a leer los datos de esa pestaña.
        tabs.addChangeListener(e -> actualizarPestanaActual());

        ventana.add(cabecera, BorderLayout.NORTH);
        ventana.add(tabs, BorderLayout.CENTER);
        ventana.setVisible(true);
    }

    private void actualizarPestanaActual() {
        int indice = tabs.getSelectedIndex();
        if (indice < 0) {
            return;
        }
        String pestana = tabs.getTitleAt(indice);
        if (pestana.equals("Clientes")) {
            cargarClientes();
        } else if (pestana.equals("Vender boleto")) {
            actualizarVenta();
        } else if (pestana.equals("Boletos")) {
            cargarBoletos();
        }
    }

    /* ===================== AYUDAS COMUNES ===================== */

    private static Border borde() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                BorderFactory.createEmptyBorder(12, 12, 12, 12));
    }

    private static void aviso(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    private static void info(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Información", JOptionPane.INFORMATION_MESSAGE);
    }

    private static boolean confirmar(Component padre, String pregunta) {
        return JOptionPane.showConfirmDialog(padre, pregunta, "Confirmar",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private static void mostrarTexto(Component padre, String titulo, String texto) {
        JTextArea area = new JTextArea(texto);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(440, 480));
        JOptionPane.showMessageDialog(padre, scroll, titulo, JOptionPane.PLAIN_MESSAGE);
    }

    /** Tabla de solo lectura (no se puede escribir en las celdas) con una sola fila seleccionable. */
    private static JTable crearTabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setDefaultEditor(Object.class, null);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        return tabla;
    }

    private static JPanel nuevoFormulario() {
        JPanel formulario = new JPanel(new GridLayout(0, 2, 5, 10));
        formulario.setBackground(FONDO);
        formulario.setBorder(borde());
        return formulario;
    }

    private static void agregarCampo(JPanel formulario, String etiqueta, JComponent campo) {
        formulario.add(new JLabel(etiqueta));
        formulario.add(campo);
    }

    private static JPanel panelBase() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        return panel;
    }

    private static JPanel barraBotones(JButton... botones) {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        barra.setOpaque(false);
        for (JButton b : botones) {
            barra.add(b);
        }
        return barra;
    }

    /** Pantalla de mantenimiento: formulario, logo y botones arriba; tabla abajo (Clientes). */
    private static JPanel armarPanelCrud(JPanel formulario, JPanel barraTabla, JTable tabla,
                                         JButton btnEliminar, JButton btnAgregar,
                                         JButton btnNuevo, JButton btnActualizar) {
        JLabel logo = new JLabel("ZBUSS", SwingConstants.CENTER);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 30f));

        JPanel botones = new JPanel(new GridLayout(2, 2, 20, 20));
        botones.setBackground(FONDO);
        botones.setBorder(borde());
        botones.add(btnEliminar);
        botones.add(btnAgregar);
        botones.add(btnNuevo);
        botones.add(btnActualizar);

        JPanel superior = new JPanel(new GridLayout(1, 3, 20, 0));
        superior.setOpaque(false);
        superior.add(formulario);
        superior.add(logo);
        superior.add(botones);

        barraTabla.setOpaque(false);
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(barraTabla, BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel panel = panelBase();
        panel.add(superior, BorderLayout.NORTH);
        panel.add(centro, BorderLayout.CENTER);
        return panel;
    }

    /* ===================== PESTAÑA CLIENTES ===================== */

    private JPanel panelClientes() {
        modeloClientes = new DefaultTableModel(new String[]{"CODIGO", "NOMBRES", "APELLIDOS", "DNI",
            "TELEFONO", "TOTAL GASTADO (S/)"}, 0);
        tablaClientes = crearTabla(modeloClientes);
        txtCliCodigo = new JTextField();
        txtCliNombre = new JTextField();
        txtCliApellido = new JTextField();
        txtCliDni = new JTextField();
        txtCliTelefono = new JTextField();
        txtCliBuscar = new JTextField();
        txtCliCodigo.setEditable(false);

        JPanel formulario = nuevoFormulario();
        agregarCampo(formulario, "Código", txtCliCodigo);
        agregarCampo(formulario, "Nombres", txtCliNombre);
        agregarCampo(formulario, "Apellidos", txtCliApellido);
        agregarCampo(formulario, "DNI", txtCliDni);
        agregarCampo(formulario, "Teléfono", txtCliTelefono);

        JPanel barraBuscar = new JPanel(new BorderLayout(5, 0));
        barraBuscar.add(new JLabel("Buscar (DNI o nombre):"), BorderLayout.WEST);
        barraBuscar.add(txtCliBuscar, BorderLayout.CENTER);
        txtCliBuscar.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                cargarClientes();
            }
        });

        tablaClientes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tablaClientes.getSelectedRow() >= 0) {
                mostrarClienteSeleccionado();
            }
        });

        JButton btnEliminar = new JButton("ELIMINAR");
        JButton btnAgregar = new JButton("AGREGAR");
        JButton btnNuevo = new JButton("NUEVO");
        JButton btnActualizar = new JButton("ACTUALIZAR");
        btnEliminar.addActionListener(e -> eliminarCliente());
        btnAgregar.addActionListener(e -> agregarCliente());
        btnNuevo.addActionListener(e -> nuevoCliente());
        btnActualizar.addActionListener(e -> actualizarCliente());

        JPanel panel = armarPanelCrud(formulario, barraBuscar, tablaClientes,
                btnEliminar, btnAgregar, btnNuevo, btnActualizar);
        cargarClientes();
        nuevoCliente();
        return panel;
    }

    private void cargarClientes() {
        String filtro = txtCliBuscar.getText().trim().toLowerCase();
        clientesMostrados.clear();
        modeloClientes.setRowCount(0);
        for (Cliente c : sistema.getClientes()) {
            if (filtro.isEmpty() || c.getDni().contains(filtro)
                    || c.getNombreCompleto().toLowerCase().contains(filtro)) {
                clientesMostrados.add(c);
                modeloClientes.addRow(new Object[]{c.getId(), c.getNombre(), c.getApellido(), c.getDni(),
                    c.getTelefono(), String.format(Locale.US, "%.2f", c.getTotalGastado())});
            }
        }
    }

    private void mostrarClienteSeleccionado() {
        Cliente c = clientesMostrados.get(tablaClientes.getSelectedRow());
        txtCliCodigo.setText(String.valueOf(c.getId()));
        txtCliNombre.setText(c.getNombre());
        txtCliApellido.setText(c.getApellido());
        txtCliDni.setText(c.getDni());
        txtCliTelefono.setText(c.getTelefono());
    }

    private void nuevoCliente() {
        tablaClientes.clearSelection();
        txtCliCodigo.setText("(automático)");
        txtCliNombre.setText("");
        txtCliApellido.setText("");
        txtCliDni.setText("");
        txtCliTelefono.setText("");
        txtCliNombre.requestFocusInWindow();
    }

    private void agregarCliente() {
        try {
            sistema.registrarCliente(txtCliNombre.getText(), txtCliApellido.getText(),
                    txtCliDni.getText(), txtCliTelefono.getText());
            cargarClientes();
            nuevoCliente();
        } catch (ZbussException ex) {
            aviso(tablaClientes, ex.getMessage());
        }
    }

    private void actualizarCliente() {
        int fila = tablaClientes.getSelectedRow();
        if (fila < 0) {
            aviso(tablaClientes, "Selecciona un cliente de la tabla para actualizarlo.");
            return;
        }
        try {
            sistema.actualizarCliente(clientesMostrados.get(fila).getId(), txtCliNombre.getText(),
                    txtCliApellido.getText(), txtCliDni.getText(), txtCliTelefono.getText());
            cargarClientes();
            nuevoCliente();
        } catch (ZbussException ex) {
            aviso(tablaClientes, ex.getMessage());
        }
    }

    private void eliminarCliente() {
        int fila = tablaClientes.getSelectedRow();
        if (fila < 0) {
            aviso(tablaClientes, "Selecciona un cliente de la tabla para eliminarlo.");
            return;
        }
        if (!confirmar(tablaClientes, "¿Eliminar al cliente seleccionado?")) {
            return;
        }
        try {
            sistema.eliminarCliente(clientesMostrados.get(fila).getId());
            cargarClientes();
            nuevoCliente();
        } catch (ZbussException ex) {
            aviso(tablaClientes, ex.getMessage());
        }
    }

    /* ===================== PESTAÑA BOLETOS ===================== */

    /** Lista de boletos vendidos, con opción de ver la boleta y cancelar. */
    private JPanel panelBoletos() {
        modeloBoletos = new DefaultTableModel(new String[]{"NRO", "EMISION", "CLIENTE", "DNI", "RUTA",
            "FECHA VIAJE", "HORA", "ASIENTO", "TOTAL (S/)", "ESTADO", "VENDEDOR"}, 0);
        tablaBoletos = crearTabla(modeloBoletos);
        int[] anchos = {40, 130, 170, 80, 160, 90, 80, 60, 80, 90, 90};
        for (int i = 0; i < anchos.length; i++) {
            tablaBoletos.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }

        JButton btnVer = new JButton("VER BOLETA");
        JButton btnCancelar = new JButton("CANCELAR BOLETO");
        btnVer.addActionListener(e -> verBoleta());
        btnCancelar.addActionListener(e -> cancelarBoleto());

        JPanel panel = panelBase();
        panel.add(barraBotones(btnVer, btnCancelar), BorderLayout.NORTH);
        panel.add(new JScrollPane(tablaBoletos), BorderLayout.CENTER);
        cargarBoletos();
        return panel;
    }

    private void cargarBoletos() {
        boletosMostrados.clear();
        modeloBoletos.setRowCount(0);
        List<Boleto> todos = sistema.getBoletos();
        for (int i = todos.size() - 1; i >= 0; i--) { // los más recientes primero
            Boleto b = todos.get(i);
            boletosMostrados.add(b);
            modeloBoletos.addRow(new Object[]{
                b.getId(),
                b.getFechaEmision().format(Boleto.FECHA_HORA),
                b.getCliente().getNombreCompleto(),
                b.getCliente().getDni(),
                b.getRuta().getOrigen() + " -> " + b.getRuta().getDestino(),
                b.getFechaViaje().format(Boleto.FECHA),
                b.getHoraViaje(),
                b.getAsiento(),
                String.format(Locale.US, "%.2f", b.getPrecioPagado()),
                b.getEstado(),
                b.getVendedor()
            });
        }
    }

    /** El boleto elegido en la tabla, o null (y avisa) si no se eligió ninguno. */
    private Boleto boletoSeleccionado() {
        int fila = tablaBoletos.getSelectedRow();
        if (fila < 0) {
            aviso(tablaBoletos, "Selecciona un boleto de la tabla.");
            return null;
        }
        return boletosMostrados.get(fila);
    }

    private void verBoleta() {
        Boleto b = boletoSeleccionado();
        if (b != null) {
            mostrarTexto(tablaBoletos, "Boleta " + b.getId(), b.generarBoleta());
        }
    }

    private void cancelarBoleto() {
        Boleto b = boletoSeleccionado();
        if (b == null) {
            return;
        }
        if (!b.estaVigente()) {
            aviso(tablaBoletos, "Ese boleto ya estaba cancelado.");
            return;
        }
        if (!confirmar(tablaBoletos, "¿Cancelar el boleto " + b.getId() + "? El asiento "
                + b.getAsiento() + " quedará libre.")) {
            return;
        }
        try {
            sistema.cancelarBoleto(b.getId());
            cargarBoletos();
            info(tablaBoletos, "Boleto cancelado. El asiento quedó libre.");
        } catch (ZbussException ex) {
            aviso(tablaBoletos, ex.getMessage());
        }
    }

    /* ===================== PESTAÑA VENDER BOLETO ===================== */

    /** Busca al cliente, elige viaje y asiento, y emite la boleta. */
    private JPanel panelVenta() {
        txtVenDni = new JTextField();
        lblVenCliente = new JLabel("(sin cliente)");
        cmbVenRuta = new JComboBox<>();
        cmbVenHora = new JComboBox<>(Sistema.HORARIOS);
        txtVenFecha = new JTextField(LocalDate.now().format(Boleto.FECHA));
        cmbVenPago = new JComboBox<>(Sistema.METODOS_PAGO);
        lblVenTotal = new JLabel("Total: S/ 0.00");
        lblVenTotal.setFont(lblVenTotal.getFont().deriveFont(Font.BOLD, 18f));
        panelAsientos = new JPanel(new GridLayout(0, 5, 6, 6));
        clienteElegido = null;
        asientoElegido = 0;

        // ----- Formulario (izquierda)
        JButton btnBuscar = new JButton("BUSCAR");
        JPanel filaDni = new JPanel(new BorderLayout(5, 0));
        filaDni.setOpaque(false);
        filaDni.add(txtVenDni, BorderLayout.CENTER);
        filaDni.add(btnBuscar, BorderLayout.EAST);

        JButton btnVerAsientos = new JButton("VER ASIENTOS");

        JPanel form = nuevoFormulario();
        agregarCampo(form, "DNI del cliente", filaDni);
        agregarCampo(form, "Cliente", lblVenCliente);
        agregarCampo(form, "Ruta", cmbVenRuta);
        agregarCampo(form, "Horario", cmbVenHora);
        agregarCampo(form, "Fecha (dd/mm/aaaa)", txtVenFecha);
        agregarCampo(form, "", btnVerAsientos);
        agregarCampo(form, "Método de pago", cmbVenPago);

        // ----- Asientos (centro)
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setBackground(FONDO);
        centro.setBorder(borde());
        centro.add(new JLabel("Asientos:  verde = libre,  rojo = ocupado,  amarillo = elegido"),
                BorderLayout.NORTH);
        panelAsientos.setOpaque(false);
        JScrollPane scroll = new JScrollPane(panelAsientos);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(FONDO);
        centro.add(scroll, BorderLayout.CENTER);

        // ----- Total y botón (abajo)
        JButton btnVender = new JButton("VENDER BOLETO");
        JPanel sur = new JPanel(new BorderLayout(15, 0));
        sur.setOpaque(false);
        sur.add(lblVenTotal, BorderLayout.WEST);
        sur.add(btnVender, BorderLayout.EAST);

        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(form, BorderLayout.WEST);
        panel.add(centro, BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);

        // ----- Eventos
        btnBuscar.addActionListener(e -> buscarCliente());
        txtVenDni.addActionListener(e -> buscarCliente());
        btnVerAsientos.addActionListener(e -> mostrarAsientos());
        txtVenFecha.addActionListener(e -> mostrarAsientos());
        cmbVenRuta.addActionListener(e -> {
            mostrarAsientos();
            actualizarTotal();
        });
        cmbVenHora.addActionListener(e -> mostrarAsientos());
        btnVender.addActionListener(e -> vender());

        actualizarVenta();
        return panel;
    }

    /** Vuelve a cargar las rutas (por si el administrador cambió algo) y redibuja los asientos. */
    private void actualizarVenta() {
        cargandoRutas = true;
        Ruta anterior = (Ruta) cmbVenRuta.getSelectedItem();
        cmbVenRuta.removeAllItems();
        for (Ruta r : sistema.getRutas()) {
            cmbVenRuta.addItem(r);
            if (anterior != null && r.getId() == anterior.getId()) {
                cmbVenRuta.setSelectedItem(r);
            }
        }
        cargandoRutas = false;

        if (clienteElegido != null && !sistema.getClientes().contains(clienteElegido)) {
            clienteElegido = null;
            lblVenCliente.setText("(sin cliente)");
        }
        mostrarAsientos();
        actualizarTotal();
    }

    private LocalDate leerFecha() {
        try {
            return LocalDate.parse(txtVenFecha.getText().trim(), Boleto.FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private void buscarCliente() {
        clienteElegido = sistema.buscarClientePorDni(txtVenDni.getText());
        if (clienteElegido == null) {
            lblVenCliente.setText("No encontrado (regístralo en la pestaña Clientes)");
        } else {
            lblVenCliente.setText(clienteElegido.getNombreCompleto());
        }
    }

    /** Dibuja un botón por asiento: verde si está libre, rojo si ya está ocupado en ese viaje. */
    private void mostrarAsientos() {
        if (cargandoRutas) {
            return;
        }
        asientoElegido = 0;
        botonesAsiento.clear();
        asientosOcupados.clear();
        panelAsientos.removeAll();

        Ruta ruta = (Ruta) cmbVenRuta.getSelectedItem();
        LocalDate fecha = leerFecha();
        if (ruta != null && fecha != null) {
            asientosOcupados.addAll(sistema.asientosOcupados(ruta, fecha, (String) cmbVenHora.getSelectedItem()));
            for (int numero = 1; numero <= ruta.getBus().getCapacidad(); numero++) {
                JButton boton = new JButton(String.valueOf(numero));
                boton.setOpaque(true);
                boton.setFocusPainted(false);
                boton.setBackground(asientosOcupados.contains(numero) ? OCUPADO : LIBRE);
                final int asiento = numero;
                boton.addActionListener(e -> elegirAsiento(asiento));
                botonesAsiento.add(boton);
                panelAsientos.add(boton);
                if (numero % 4 == 2) {
                    panelAsientos.add(new JLabel()); // pasillo del bus
                }
            }
        }
        panelAsientos.revalidate();
        panelAsientos.repaint();
    }

    private void elegirAsiento(int numero) {
        if (asientosOcupados.contains(numero)) {
            aviso(panelAsientos, "El asiento " + numero + " ya está ocupado para ese viaje.");
            return;
        }
        if (asientoElegido > 0) {
            botonesAsiento.get(asientoElegido - 1).setBackground(LIBRE);
        }
        asientoElegido = numero;
        botonesAsiento.get(numero - 1).setBackground(ELEGIDO);
    }

    private void actualizarTotal() {
        if (cargandoRutas) {
            return;
        }
        Ruta ruta = (Ruta) cmbVenRuta.getSelectedItem();
        double total = 0;
        if (ruta != null) {
            total = ruta.getPrecio();
        }
        lblVenTotal.setText(String.format(Locale.US, "Total: S/ %.2f", total));
    }

    private void vender() {
        try {
            if (clienteElegido == null) {
                throw new ZbussException("Busca un cliente por su DNI antes de vender.");
            }
            LocalDate fecha = leerFecha();
            if (fecha == null) {
                throw new ZbussException("Fecha inválida. Usa el formato dd/mm/aaaa (ej. 25/12/2026).");
            }
            if (asientoElegido == 0) {
                throw new ZbussException("Elige un asiento libre.");
            }
            Boleto b = sistema.venderBoleto(clienteElegido, (Ruta) cmbVenRuta.getSelectedItem(), fecha,
                    (String) cmbVenHora.getSelectedItem(), asientoElegido, (String) cmbVenPago.getSelectedItem(), usuario);
            mostrarTexto(panelAsientos, "Boleta emitida", b.generarBoleta());
            limpiarVenta();
        } catch (ZbussException ex) {
            aviso(panelAsientos, ex.getMessage());
            mostrarAsientos();
        }
    }

    private void limpiarVenta() {
        txtVenDni.setText("");
        lblVenCliente.setText("(sin cliente)");
        clienteElegido = null;
        mostrarAsientos();
        actualizarTotal();
    }
}
