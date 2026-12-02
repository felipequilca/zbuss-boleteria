package boletaavanceproyecto;

import boletaavanceproyecto.Modelo.ZbussException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Sistema Automatizado de Boletería ZBUSS SAC.
 * Los datos se guardan en SQL Server (base TU_BASE). La conexión se configura en BaseDatos.java.
 * Usuarios de prueba: admin / 1234 (Administrador) y vendedor / 1234 (Vendedor).
 */
public class BoletaAVANCEProyecto {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // si falla, se usa el aspecto por defecto
        }
        SwingUtilities.invokeLater(() -> {
            try {
                Sistema sistema = new Sistema(new BaseDatos());
                new Interfaz(sistema).mostrarLogin();
            } catch (ZbussException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "No se pudo iniciar el sistema",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
