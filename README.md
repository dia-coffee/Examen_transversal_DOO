# RutaLimpia

**Sistema de gestión de servicio de limpieza especializada**

Aplicación de escritorio en JavaFX para registrar, consultar, buscar, editar y eliminar solicitudes de limpieza de vidrios y de tapices, calcular su valor en pesos chilenos y guardar la información en una base de datos relacional.

![Java](https://img.shields.io/badge/Java-21-orange)
![JavaFX](https://img.shields.io/badge/JavaFX-MVC-blue)
![Maven](https://img.shields.io/badge/Maven-build-red)
![MySQL](https://img.shields.io/badge/MySQL-JDBC-informational)

> Proyecto académico de **DSY1102 – Programación Orientada a Objetos** (Evaluación Final Transversal).
> Todos los datos son ficticios y la aplicación no usa servicios externos.
>
> **Estado:** funcionalidades implementadas; en fase de pruebas finales y cierre.

## Contexto del problema

RutaLimpia es un servicio de limpieza especializada que atiende solicitudes de **limpieza de vidrios** y de **limpieza de tapices**. Hasta ahora llevaba el registro en planillas, lo que provocaba códigos duplicados, errores de cobro y dificultades de seguimiento.

La aplicación reemplaza las planillas y permite:

- registrar solicitudes asociadas a un contratante, con códigos únicos;
- calcular automáticamente el valor de cada solicitud según su tipo;
- listar, buscar en tiempo real, editar y eliminar solicitudes;
- conservar la información en una base de datos relacional (MySQL).

## Equipo

| Integrante | Usuario de GitHub | Áreas principales |
|---|---|---|
| Diana Fuentes Godoy | [@dia-coffee](https://github.com/dia-coffee) | Base de datos y vistas. |
| Leslie Henríquez Cayuqueo | [@cosmolinda](https://github.com/cosmolinda) | Modelo OOP, lógica de negocio y controladores  |

- **Sección:** 004D
- **Docente:** Arturo Vargas

## Estado del proyecto

**Funcionalidades**

- [x] RF1 – Registrar solicitud en una vista secundaria (contratante existente o nuevo)
- [x] RF2 – Listar solicitudes en `TableView` respaldado por `ObservableList`
- [x] RF3 – Búsqueda en tiempo real por código o nombre del contratante
- [x] RF4 – Editar solicitud con formulario precargado y código bloqueado
- [x] RF5 – Eliminar solicitud con confirmación
- [x] RF6 – Mostrar solo los campos propios del tipo de solicitud elegido
- [x] RF7 – Hoja CSS propia aplicada a todas las vistas
- [x] RF8 – Persistencia exclusiva en MySQL
- [x] R2 – Máximo 5 solicitudes por contratante (contando todos los estados)
- [x] I1 – Tema visual acorde al contexto de RutaLimpia

**Modelo y base de datos**

- [x] Clases del modelo con atributos privados tipados, constructores y getters/setters
- [x] Script SQL depurado (tablas, restricciones y datos ficticios) en `database/`
- [x] MER normalizado (3FN) en `database/`, coherente con el script

**Cierre**

- [ ] Pruebas manuales completas
- [ ] Entrega en AVA (ZIP con `.git` + URL del repositorio)

## Funcionalidades

- **Ventana principal:** tarjetas con el total de órdenes, pendientes, en proceso y valor total; tabla de solicitudes con el estado resaltado por color; panel con el resumen (`obtenerResumen()`) de la solicitud seleccionada y botón para copiarlo.
- **Búsqueda y filtro:** el texto ingresado filtra mientras se escribe, por código de la orden, descripción, y código o nombre del contratante; un selector filtra por estado.
- **Formulario de registro y edición** (ventana modal): contratante existente o nuevo dentro del mismo flujo, campos específicos según el tipo de servicio, valor estimado en vivo y cupo disponible del contratante (regla R2). Al editar, el código y el tipo quedan bloqueados.
- **Acciones sobre la tabla:** botones, menú contextual (clic derecho), doble clic para editar y tecla `Supr` para eliminar. «Avanzar estado» recorre `PENDIENTE` → `EN PROCESO` → `FINALIZADA` y vuelve a `PENDIENTE`.
- **Mensajes:** cada validación fallida o error de base de datos se informa con un cuadro de diálogo descriptivo; la tabla solo se actualiza después de que MySQL confirma la operación.

## Reglas de negocio

### Tipos de solicitud y cálculo del valor

`OrdenLimpieza` es la clase abstracta que agrupa los atributos comunes (código, descripción, cantidad de visitas, estado y contratante) e implementa la interfaz `Resumible`. Cada subtipo agrega dos atributos propios y redefine `calcularValor()` y `obtenerResumen()`.

| Tipo | Atributos propios | Valor (CLP) |
|---|---|---|
| `LimpiezaVidrios` | metros cuadrados (1–500), acceso (normal / especial) | visitas × metros cuadrados × tarifa (normal $50 · especial $150) |
| `LimpiezaTapices` | material (tela / cuero), tratamiento (normal / profundo) | visitas × (tarifa por material + recargo por tratamiento); tela $2.000 · cuero $3.500 · normal $0 · profundo $500 |

Casos de referencia del enunciado:

| Caso | Datos | Valor esperado |
|---|---|---|
| Ejemplo 1 | Vidrios, 2 visitas, 10 m², acceso especial | $3.000 |
| Ejemplo 2 | Tapices, 3 visitas, cuero, tratamiento profundo | $12.000 |

En los datos de ejemplo del script, estos casos son `LIM-0001` y `LIM-0002`.

Los valores categóricos (estado, acceso, material y tratamiento) se almacenan en mayúsculas: `PENDIENTE`, `EN PROCESO`, `FINALIZADA`, `NORMAL`, `ESPECIAL`, `TELA`, `CUERO`, `PROFUNDO`.

### Contratante y solicitudes

- Contratante: código único `ENT-0001`; nombre y correo obligatorios, con correo de formato válido.
- Un contratante puede tener cero o muchas solicitudes; cada solicitud pertenece a exactamente un contratante.
- **Regla R2:** máximo 5 solicitudes por contratante, contando todos los estados. Se valida en `RutaLimpiaRepository` al registrar una solicitud y también al reasignarla a otro contratante durante una edición.
- Código de solicitud `LIM-0001`: único entre ambos tipos e inmutable después del registro.
- Estados: toda solicitud nueva inicia en `PENDIENTE`.
- Validaciones: descripción y datos del contratante no vacíos; visitas entre 1 y 100; rangos y opciones válidas según el tipo; código con formato válido y no duplicado; contratante existente o registrado durante el ingreso. Los errores se informan con mensajes descriptivos mediante `ValidacionException` (reglas del modelo y del Repository) y `PersistenciaException` (errores de acceso a datos).

## Arquitectura

El proyecto sigue el patrón Modelo-Vista-Controlador y accede a los datos mediante DAO/Repository. Los controladores solo conocen al Repository; el Repository depende de las interfaces DAO; el SQL y la conexión viven únicamente en los DAO concretos. `App` compone las piezas (DAO → Repository) e inyecta el Repository en `MainController` mediante `setControllerFactory`.

```mermaid
flowchart LR
    U[Usuario] -->|eventos| V["Vista<br/>FXML + CSS"]
    V --> C["Controladores<br/>MainController<br/>FormularioOrdenController"]
    C -->|solicita operación| R["RutaLimpiaRepository"]
    R -->|usa el contrato| I["Interfaces DAO<br/>OrdenLimpiezaDAO<br/>ContratanteDAO"]
    D["DAOs MySQL (JDBC)<br/>OrdenLimpiezaMySQLDAO<br/>ContratanteMySQLDAO"] -.->|implementan| I
    D -->|abre conexión| K["ConexionMySQL"]
    K --> DB[("MySQL")]
    R -->|objetos del modelo| C
    C -->|actualiza| O["ObservableList"]
    O -->|refresco automático| V
```

### Modelo de clases

```mermaid
classDiagram
    class Resumible {
        <<interface>>
        +obtenerResumen() String
    }

    class OrdenLimpieza {
        <<abstract>>
        -String codigo
        -String descripcion
        -int cantidadVisitas
        -String estado
        -Contratante contratante
        +getTipo()* String
        +calcularValor()* double
    }

    class LimpiezaVidrios {
        -int metrosCuadrados
        -String acceso
        +getTipo() String
        +calcularValor() double
        +obtenerResumen() String
    }

    class LimpiezaTapices {
        -String material
        -String tratamiento
        +getTipo() String
        +calcularValor() double
        +obtenerResumen() String
    }

    class Contratante {
        -String codigo
        -String nombre
        -String correo
    }

    Resumible <|.. OrdenLimpieza
    OrdenLimpieza <|-- LimpiezaVidrios
    OrdenLimpieza <|-- LimpiezaTapices
    OrdenLimpieza "0..*" --> "1" Contratante : pertenece a
```

El diagrama omite constructores y métodos de acceso. Todas las clases del modelo tienen atributos privados tipados, constructores y getters/setters; las validaciones viven en los setters y constructores.

### Responsabilidades por capa

| Capa | Clases | Responsabilidad |
|---|---|---|
| Modelo | `model/` | Entidades, reglas de validación, cálculo del valor y resumen |
| Vista | `resources/view/` | Pantallas FXML y hoja de estilos CSS |
| Controlador | `MainController`, `FormularioOrdenController` | Eventos, navegación entre vistas, actualización de la `ObservableList` |
| Repository | `RutaLimpiaRepository` | Punto único de acceso a datos para los controladores; regla R2; búsqueda |
| Contrato de datos | `OrdenLimpiezaDAO`, `ContratanteDAO` | Interfaces que definen las operaciones de persistencia |
| DAO concreto | `OrdenLimpiezaMySQLDAO`, `ContratanteMySQLDAO` | Implementación JDBC con `PreparedStatement` |
| Conexión | `ConexionMySQL` | Parámetros centralizados, apertura y cierre de la conexión |

## Base de datos

![Modelo entidad-relación de RutaLimpia](database/MER_RutaLimpia.png)

- **Motor:** MySQL 8.0.16 o superior (las restricciones `CHECK` se aplican desde esa versión).
- **Tablas:** `CONTRATANTE`, `ORDEN_LIMPIEZA` (campos comunes y columna `TIPO`), `LIMPIEZA_VIDRIOS` y `LIMPIEZA_TAPICES` (una tabla por subtipo, cuya clave primaria es a la vez clave foránea hacia `ORDEN_LIMPIEZA`).
- **Restricciones:** claves primarias y foráneas, formato de códigos (`ENT-0000`, `LIM-0000`), rangos de visitas y metros cuadrados, y listas de valores permitidos para tipo, estado, acceso, material y tratamiento.
- **Script de creación y datos de ejemplo:** `database/script_rutalimpia.sql`. Crea el usuario `alumno_java` (solo `SELECT`, `INSERT`, `UPDATE` y `DELETE`), elimina y vuelve a crear las tablas, por lo que borra los datos existentes, y carga 4 contratantes y 9 órdenes (3 por estado). `ENT-0001` tiene 5 órdenes para probar la regla R2 y `ENT-0004` ninguna.

Persistencia:

- todas las sentencias usan `PreparedStatement` con parámetros tipados;
- las operaciones de escritura verifican las filas afectadas;
- `Connection`, `PreparedStatement` y `ResultSet` se liberan con try-with-resources;
- registrar, editar y eliminar una solicitud tocan la tabla padre y la hija dentro de una transacción (commit / rollback), de modo que no quedan registros a medias.

## Cómo ejecutar

### Requisitos

- JDK 21
- Maven
- MySQL 8.0.16 o superior
- Opcional: IntelliJ IDEA y Scene Builder

## Estructura del repositorio

```
Examen_transversal_DOO/
├── database/
│   ├── script_rutalimpia.sql          # tablas, restricciones y datos de ejemplo
│   └── MER_RutaLimpia.png             # modelo entidad-relación
├── src/main/
│   ├── java/
│   │   ├── app/App.java               # punto de entrada JavaFX; compone DAO, Repository y controlador
│   │   ├── model/                     # Resumible, OrdenLimpieza, LimpiezaVidrios, LimpiezaTapices, Contratante, ValidacionException
│   │   ├── dao/                       # interfaces DAO, implementaciones MySQL y PersistenciaException
│   │   ├── database/ConexionMySQL.java
│   │   ├── repository/RutaLimpiaRepository.java
│   │   └── controller/                # MainController y FormularioOrdenController
│   └── resources/view/                # main-view.fxml, formulario-orden.fxml y estilos.css
├── .gitignore
├── pom.xml
└── README.md
```

## Pruebas manuales

- [ ] Las nueve órdenes de ejemplo suman $38.500; `LIM-0001` y `LIM-0002` (los ejemplos del enunciado) muestran $3.000 y $12.000
- [ ] Se rechazan código duplicado, código con formato inválido, campos vacíos, cantidades fuera de rango y correo inválido
- [ ] Registro con contratante existente y con contratante nuevo
- [ ] Edición con código y tipo bloqueados; cancelar no altera los datos
- [ ] Eliminación cancelada y eliminación confirmada; sin selección se informa al usuario
- [ ] La búsqueda se actualiza mientras se escribe y recupera todos los registros al limpiarla; el filtro por estado funciona
- [ ] Los datos siguen ahí al cerrar y volver a abrir la aplicación
- [ ] Con MySQL apagado se muestra un mensaje de error y no se informa una operación exitosa
- [ ] R2: la sexta solicitud de `ENT-0001` se rechaza con mensaje, también al reasignar otra solicitud a ese contratante durante una edición
- [ ] El tema visual (I1) se aplica a la ventana principal, al formulario y a los cuadros de diálogo

## Trabajo con Git

- `main` se mantiene estable; cada funcionalidad se desarrolla en una rama propia (por ejemplo, `feature/modelo`) y se integra con un Pull Request revisado por la otra persona del equipo
- Los commits describen el cambio concreto realizado
- Cada integrante trabaja desde su propia cuenta de GitHub

## Herramientas utilizadas para escribir este Readme

- https://www.aluracursos.com/blog/como-escribir-un-readme-increible-en-tu-github
- https://docs.github.com/es/get-started/writing-on-github/working-with-advanced-formatting/organizing-information-with-tables
- https://docs.github.com/es/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams

## Créditos

Proyecto desarrollado por Diana Fuentes Godoy y Leslie Henríquez Cayuqueo (sección 004D) para la asignatura DSY1102 – Programación Orientada a Objetos. Docente: Arturo Vargas.
