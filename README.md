# ZBUSS SAC – Sistema Automatizado de Boletería

Sistema de escritorio para la venta de boletos de bus de la empresa ficticia **ZBUSS SAC**, que ofrece viajes desde y hacia Lima (Huacho, Barranca, Huaral, Ica, Trujillo, Arequipa y Cusco). Permite registrar clientes, vender boletos eligiendo el asiento en un mapa del bus, emitir la boleta y cancelar boletos.

Proyecto final grupal del curso de **Programación Orientada a Objetos (POO)** – Ingeniería de Sistemas, Universidad Tecnológica del Perú (UTP), 2026.

![Pantalla de venta de boletos](docs/img/03-vender-boleto.png)

## Funcionalidades

- **Inicio de sesión** con 2 roles (Administrador y Vendedor). Tiene 3 intentos; al tercer error muestra "Sistema bloqueado" y se cierra el programa.
- **Clientes:** registrar, actualizar, eliminar y buscar por DNI o nombre.
  - El DNI debe tener exactamente 8 dígitos y no se puede repetir.
  - El teléfono es opcional; si se escribe, debe tener 9 dígitos.
  - No se puede eliminar a un cliente que tiene boletos.
  - La tabla muestra el total gastado de cada cliente.
- **Venta de boletos:** se busca al cliente por DNI y se elige ruta, horario, fecha y método de pago (efectivo, Yape o tarjeta).
- **Mapa de asientos** de 40 lugares: verde = libre, rojo = ocupado, amarillo = elegido. Los asientos ocupados no se pueden elegir.
- **Boleta** con datos del viaje, subtotal, IGV (18 %) y total, que se muestra en pantalla.
- **Listado de boletos** con opción de volver a ver la boleta.
- **Cancelación de boletos:** cambia el estado a CANCELADO, libera el asiento y resta el monto al total gastado del cliente.
- **Datos iniciales** en la base: buses de 40 asientos, rutas con su precio, 10 horarios de salida y 2 usuarios de prueba.

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 17 | Lenguaje principal |
| Maven | Gestión del proyecto y dependencias |
| Swing | Interfaz gráfica de escritorio |
| SQL Server (alojado en somee.com) | Base de datos |
| JDBC + `mssql-jdbc` | Conexión Java ↔ SQL Server |
| NetBeans | IDE de desarrollo |

## Conceptos de POO aplicados

- **Encapsulamiento:** los atributos son privados o protegidos y se acceden con getters y setters.
- **Herencia:** `Cliente` hereda de `Persona`; `Administrador` y `Vendedor` heredan de `Usuario`; `ZbussException` hereda de `Exception`.
- **Abstracción:** `Persona` y `Usuario` son clases abstractas y no se pueden instanciar directamente. Obligan a las hijas a implementar métodos como `getTipo()`, `getRol()` y `mostrarMenu()`.
- **Polimorfismo:** al llamar a `mostrarMenu()` sobre un `Usuario`, cada subclase devuelve sus propias opciones, y la interfaz arma las pestañas con ese resultado.
- **Composición:** un `Boleto` tiene un `Cliente` y una `Ruta`, y una `Ruta` tiene un `Bus`.
- **Manejo de excepciones:** `ZbussException` representa los errores de validación y de negocio (DNI inválido, asiento ocupado, etc.) y la interfaz los muestra en cuadros de aviso.

## Arquitectura

El sistema está dividido en 3 capas; cada una solo conoce a la que tiene debajo:

```
Interfaz (Swing)  →  Sistema (lógica y validaciones)  →  BaseDatos (JDBC)  →  SQL Server
```

Las clases de `Modelo` son compartidas por todas las capas.

### Seguridad

- Las contraseñas se guardan como **hash SHA-256**, no en texto plano.
- Todas las consultas con datos del usuario usan **`PreparedStatement`** para evitar inyección SQL.
- Los datos se validan en Java (`Sistema` y `Modelo`) y también con restricciones en la base de datos. Un índice único filtrado impide vender dos veces el mismo asiento para el mismo viaje.

## Estructura del proyecto

```
zbuss-boleteria/
├── docs/
│   └── img/                      # Capturas de pantalla del README
├── sql/
│   └── ZBUSS.sql                 # Crea las tablas y los datos de prueba
├── src/main/java/boletaavanceproyecto/
│   ├── BoletaAVANCEProyecto.java # Clase main: abre el login
│   ├── Modelo.java               # Clases del negocio
│   ├── Sistema.java              # Lógica y validaciones
│   ├── BaseDatos.java            # Acceso a SQL Server
│   └── Interfaz.java             # Ventanas Swing
├── pom.xml
└── README.md
```

| Clase | Responsabilidad |
|---|---|
| `BoletaAVANCEProyecto` | Clase principal. Abre la ventana de inicio de sesión. |
| `Modelo` | Clase contenedora con las clases del negocio como clases estáticas internas: `Persona` y `Usuario` (abstractas), `Cliente`, `Administrador`, `Vendedor`, `Bus`, `Ruta`, `Boleto` y `ZbussException`. |
| `Sistema` | Login, gestión de clientes, venta y cancelación de boletos, con sus validaciones. |
| `BaseDatos` | Lectura y escritura en SQL Server con JDBC y `PreparedStatement`. |
| `Interfaz` | Login y ventana principal con 3 pestañas: **Clientes**, **Vender boleto** (con mapa de asientos) y **Boletos**. |

## Requisitos

- JDK 17 o superior
- Apache NetBeans (con soporte para Maven)
- Conexión a internet (la base de datos está en un servidor en la nube)

## Cómo ejecutarlo en NetBeans

1. **Clona o descarga** el repositorio:
   ```bash
   git clone https://github.com/felipequilca/zbuss-boleteria.git
   ```
2. **Prepara la base de datos:** crea una base vacía en tu servidor de SQL Server (por ejemplo, desde el panel de somee.com o SQL Server Management Studio) y ejecuta sobre ella el script `sql/ZBUSS.sql`. El script no crea la base; solo crea las tablas y carga los datos de prueba.
3. **Abre el proyecto** en NetBeans: `Archivo > Abrir proyecto` y selecciona la carpeta del repositorio.
4. **Configura la conexión:** abre `BaseDatos.java`. En el constructor verás valores de ejemplo (`TU_SERVIDOR`, `TU_BASE`, `TU_USUARIO` y `TU_CLAVE`); reemplázalos por los datos reales de tu base:
   ```java
   this.url = "jdbc:sqlserver://TU_SERVIDOR:1433;"
           + "databaseName=TU_BASE;encrypt=true;trustServerCertificate=true";
   this.usuario = "TU_USUARIO";
   this.clave = "TU_CLAVE";
   ```
   >  **No subas tus credenciales reales a GitHub.** Esos valores son solo un ejemplo.
5. **Descarga las dependencias:** clic derecho sobre el proyecto > `Build`. Maven descarga el driver `mssql-jdbc` automáticamente desde el `pom.xml`.
6. **Ejecuta** con `Run` (F6). Si NetBeans no detecta la clase principal, elígela manualmente: `boletaavanceproyecto.BoletaAVANCEProyecto`.
7. Inicia sesión con uno de los usuarios de prueba.

Si aparece el error "No se pudo conectar a SQL Server", revisa los datos del paso 4 y tu conexión a internet.

## Usuarios de prueba

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `1234` | Administrador |
| `vendedor` | `1234` | Vendedor |

## Capturas de pantalla

**Inicio de sesión**

![Inicio de sesión](docs/img/01-login.png)

**Clientes**

![Pestaña Clientes](docs/img/02-clientes.png)

**Vender boleto (mapa de asientos)**

![Pestaña Vender boleto](docs/img/03-vender-boleto.png)

**Boletos**

![Pestaña Boletos](docs/img/04-boletos.png)

<details>
<summary>Más capturas de la pestaña "Vender boleto"</summary>

**Selección de ruta**

![Rutas](docs/img/05-rutas.png)

**Selección de horario**

![Horarios](docs/img/06-horarios.png)

**Método de pago**

![Método de pago](docs/img/07-metodo-pago.png)

</details>

## Integrantes

- Becerra Bedrillana, Johan Steven
- Carrizales Salinas, Fabian Jaren
- Quilca Tito, Felipe Jesus
- Valencia Espinoza, Rodrigo Alonso
- Villanueva Vicente, Gerardo Javier

**Docente:** Jaramillo Moreno, Jaime

## Limitaciones actuales

- El Administrador y el Vendedor ven las mismas pestañas; el rol existe en el modelo, pero aún no tiene funciones exclusivas.
- Los buses, las rutas y los usuarios no se gestionan desde la interfaz; se cargan desde el script SQL.
- Los datos se cargan en memoria al iniciar; si dos personas usan el sistema a la vez en computadoras distintas, no ven los cambios del otro hasta reiniciar.
- La venta valida que la fecha no sea anterior a hoy, pero no valida la hora de salida.
- La boleta se muestra en pantalla como texto; no se imprime ni se envía a facturación electrónica.
- Los datos de conexión a la base de datos están escritos en el código fuente.

## Posibles mejoras futuras

- Dar funciones exclusivas al Administrador (gestión de buses, rutas y usuarios).
- Actualizar los datos entre varias computadoras sin reiniciar.
- Validar también la hora de salida.
- Controlar la disponibilidad de cada bus entre rutas distintas.
- Imprimir la boleta o exportarla a PDF.
- Mover los datos de conexión a un archivo de configuración fuera del código.
