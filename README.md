# RutaLimpia

**Sistema de gestión de servicio de limpieza especializada**

Aplicación de escritorio en JavaFX para registrar, consultar, buscar, editar y eliminar solicitudes de limpieza de vidrios y de tapices, calcular su valor en pesos chilenos y guardar la información en una base de datos relacional.

![Java](https://img.shields.io/badge/Java-21-orange)
![JavaFX](https://img.shields.io/badge/JavaFX-MVC-blue)
![Maven](https://img.shields.io/badge/Maven-build-red)
![MySQL](https://img.shields.io/badge/MySQL-JDBC-informational)

> Proyecto académico de **DSY1102 – Programación Orientada a Objetos** (Evaluación Final Transversal).Scene Builder
> Todos los datos son ficticios y la aplicación no usa servicios externos.
>
> **Estado: en desarrollo.** Este README parte con el diseño inicial y se actualiza a medida que avanza el proyecto.

## Contexto del problema

RutaLimpia es un servicio de limpieza especializada que atiende solicitudes de **limpieza de vidrios** y de **limpieza de tapices**. Hasta ahora llevaba el registro en planillas, lo que provocaba códigos duplicados, errores de cobro y dificultades de seguimiento.

La aplicación busca reemplazar las planillas y permitir:

- registrar solicitudes asociadas a un contratante, con códigos únicos;
- calcular automáticamente el valor de cada solicitud según su tipo;
- listar, buscar en tiempo real, editar y eliminar solicitudes;
- conservar la información en una base de datos relacional (MySQL).

## Equipo

| Integrante | Usuario de GitHub | Áreas principales |
|---|---|---|
| Diana Fuentes Godoy | [@dia-coffee](https://github.com/dia-coffee) | En discusión  |
| Leslie Henríquez Cayuqueo | [@cosmolinda](https://github.com/cosmolinda) | En discusión |

- **Sección:** 004D
- **Docente:** Arturo Vargas

## Estado del proyecto

**Fase actual:** diseño inicial y configuración del repositorio.

**Funcionalidades**

- [ ] RF1 – Registrar solicitud en una vista secundaria (contratante existente o nuevo)
- [ ] RF2 – Listar solicitudes en `TableView` respaldado por `ObservableList`
- [ ] RF3 – Búsqueda en tiempo real por código o nombre del contratante
- [ ] RF4 – Editar solicitud con formulario precargado y código bloqueado
- [ ] RF5 – Eliminar solicitud con confirmación
- [ ] RF6 – Habilitar solo los campos propios del tipo de solicitud elegido
- [ ] RF7 – Hoja CSS propia aplicada a todas las vistas
- [ ] RF8 – Persistencia exclusiva en MySQL
- [ ] R2 – Máximo 5 solicitudes por contratante (contando todos los estados)
- [ ] I1 – Tema visual acorde al contexto de RutaLimpia

**Modelo y base de datos**

- [x] Diseño inicial (borrador) de clases y modelo de datos
- [ ] Clases del modelo con atributos privados tipados, constructores y getters/setters
- [ ] Script SQL (tablas, restricciones y datos ficticios) en `database/`
- [ ] MER normalizado (3FN) como archivo de imagen o PDF en `database/`, coherente con el script

**Cierre**

- [ ] Pruebas manuales completas
- [ ] Entrega en AVA (ZIP con `.git` + URL del repositorio)

## Reglas de negocio

### Tipos de solicitud y cálculo del valor

`OrdenLimpieza` es la clase abstracta con los atributos comunes: código, descripción, cantidad de visitas, estado y referencia al contratante. Cada subtipo agrega dos atributos propios y redefine `calcularValor()`. Ambos implementan la interfaz de negocio `Resumible` (`obtenerResumen()`).

| Tipo | Atributos propios | Valor (CLP) |
|---|---|---|
| `LimpiezaVidrios` | metros cuadrados (1–500), acceso (normal / especial) | visitas × metros cuadrados × tarifa (normal $50 · especial $150) |
| `LimpiezaTapices` | material (tela / cuero), tratamiento (normal / profundo) | visitas × (tarifa por material + recargo por tratamiento); tela $2.000 · cuero $3.500 · normal $0 · profundo $500 |

Casos de prueba de referencia:

| Código | Datos | Valor esperado |
|---|---|---|
| LIM-0001 | LimpiezaVidrios, 2 visitas, 10 m², acceso especial | $3.000 |
| LIM-0002 | LimpiezaTapices, 3 visitas, cuero, tratamiento profundo | $12.000 |

### Contratante y solicitudes

- Contratante: código único `ENT-0001`; nombre y correo obligatorios, con correo de formato válido.
- Un contratante puede tener cero o muchas solicitudes; cada solicitud pertenece a exactamente un contratante.
- **Regla R2:** máximo 5 solicitudes por contratante, contando todos los estados; el exceso se rechaza con un mensaje descriptivo.
- Código de solicitud `LIM-0001`: único entre ambos tipos e inmutable después del registro.
- Estados: `Pendiente` → `En proceso` → `Finalizada`; toda solicitud nueva inicia en `Pendiente`.
- Validaciones: descripción y datos del contratante no vacíos; visitas entre 1 y 100; rangos y opciones válidas según el tipo; código válido y no duplicado; contratante existente o registrado durante el ingreso. Los errores se rechazan con mensajes descriptivos y se capturan con excepciones específicas.

## Diseño inicial

Este diseño es un borrador y puede cambiar durante el desarrollo.

### Arquitectura

El proyecto sigue el patrón Modelo-Vista-Controlador y accede a los datos mediante DAO/Repository. El controlador solo conoce al Repository, el Repository depende de la interfaz DAO y el SQL vive únicamente en el DAO concreto.

```mermaid
flowchart LR
    U[Usuario] -->|Evento de la interfaz| V["Vista (FXML + CSS)"]
    V -->|"@FXML / eventos"| C[Controlador]
    C -->|Solicita operación| R[Repository]
    R -->|Usa el contrato| I[Interfaz DAO]
    D["DAO concreto (JDBC)"] -.->|implementa| I
    D -->|PreparedStatement| DB[("MySQL")]
    DB -->|"ResultSet / filas"| D
    D -->|Objetos del modelo| R
    R -->|Resultado| C
    C -->|Refresca| O[ObservableList]
    O -->|Actualización automática| V
```

### Modelo de clases

```mermaid
classDiagram
    class Resumible {
        <<interface>>
        +obtenerResumen() String
    }

    class Contratante {
        -String codigo
        -String nombre
        -String correo
        +getCodigo() String
        +getNombre() String
        +getCorreo() String
    }

    class OrdenLimpieza {
        <<abstract>>
        -String codigo
        -String descripcion
        -int cantidadVisitas
        -String estado
        -Contratante contratante
        +calcularValor()* int
    }

    class LimpiezaVidrios {
        -int metrosCuadrados
        -String acceso
        +calcularValor() int
        +obtenerResumen() String
    }

    class LimpiezaTapices {
        -String material
        -String tratamiento
        +calcularValor() int
        +obtenerResumen() String
    }

    OrdenLimpieza "0..*" --> "1" Contratante : pertenece a
    OrdenLimpieza <|-- LimpiezaVidrios
    OrdenLimpieza <|-- LimpiezaTapices
    Resumible <|.. LimpiezaVidrios
    Resumible <|.. LimpiezaTapices
```

El diagrama es simplificado: omite constructores y métodos de acceso (`Contratante` muestra solo sus getters a modo de ejemplo). En el código, todas las clases del modelo tienen atributos privados tipados, constructores y getters/setters.

### Modelo de datos

Objetivos del diseño de persistencia:

- esquema normalizado hasta tercera forma normal, sin redundancias ni pérdida de los atributos específicos de cada subtipo;
- operaciones CRUD con `PreparedStatement` y parámetros tipados, verificando las filas afectadas;
- liberación de `Connection`, `PreparedStatement` y `ResultSet` con try-with-resources;
- escrituras que afectan más de una tabla dentro de una transacción (commit / rollback).

```mermaid
erDiagram
    CONTRATANTE ||--o{ ORDEN_LIMPIEZA : solicita
    ORDEN_LIMPIEZA ||--o| LIMPIEZA_VIDRIOS : especializa
    ORDEN_LIMPIEZA ||--o| LIMPIEZA_TAPICES : especializa

    CONTRATANTE {
        varchar codigo PK "ENT-XXXX (UNIQUE)"
        varchar nombre "NOT NULL"
        varchar correo "NOT NULL"
    }

    ORDEN_LIMPIEZA {
        varchar codigo PK "LIM-XXXX (UNIQUE)"
        varchar tipo "VIDRIOS / TAPICES"
        varchar descripcion "NOT NULL"
        int cantidad_visitas "CHECK 1..100"
        varchar estado "Pendiente / En proceso / Finalizada"
        varchar contratante_codigo FK "NOT NULL"
    }

    LIMPIEZA_VIDRIOS {
        varchar orden_codigo PK, FK
        int metros_cuadrados "CHECK 1..500"
        varchar acceso "normal / especial"
    }

    LIMPIEZA_TAPICES {
        varchar orden_codigo PK, FK
        varchar material "tela / cuero"
        varchar tratamiento "normal / profundo"
    }
```

El diagrama anterior es un borrador de ejemplo: El MER normalizado que se entregara es un archivo de imagen o PDF en `database/` (por ejemplo `MER_RutaLimpia.png`), que debe coincidir tabla por tabla con `script_rutalimpia.sql`; este diagrama se actualizara cuando el diseño final esté cerrado.

### Pendientes de diseño

- Garantizar la consistencia entre `tipo` y la tabla hija correspondiente (por ejemplo, FK compuesta y `CHECK`, o prescindir de `tipo`).
- Definir las restricciones `CHECK` de estado, acceso, material y tratamiento en el script SQL.

## Estructura planificada del repositorio

```
RutaLimpia/
├── database/
│   ├── script_rutalimpia.sql          # creación de tablas y restricciones + datos ficticios
│   └── MER_RutaLimpia.png             # modelo entidad-relación (se agrega al cerrar el diseño)
├── src/
│   └── main/
│       ├── java/com/rutalimpia/
│       │   ├── MainApp.java           # punto de entrada JavaFX
│       │   ├── model/                 # Contratante, OrdenLimpieza, LimpiezaVidrios, LimpiezaTapices, Resumible
│       │   ├── exception/             # excepciones específicas de dominio y persistencia
│       │   ├── dao/                   # interfaces DAO, implementaciones JDBC y ConexionBD
│       │   ├── repository/            # acceso centralizado a datos y reglas (incluida R2)
│       │   └── controller/            # controladores FXML
│       └── resources/com/rutalimpia/
│           ├── view/                  # vistas .fxml (Scene Builder)
│           └── css/                   # hoja de estilos (tema visual, I1)
├── .gitignore
├── pom.xml
└── README.md
```

## Cómo ejecutar

### Requisitos

- JDK 21
- Maven
- MySQL
- IntelliJ IDEA y Scene Builder

### Instalación y ejecución

Se completará cuando exista la primera versión ejecutable: clonar el repositorio, crear la base con el script de `database/`, configurar la conexión y ejecutar con Maven.

## Trabajo con Git

- `main` se mantiene estable; cada funcionalidad se desarrolla en una rama propia (por ejemplo, `feature/modelo`) y se integra con un Pull Request revisado por la otra persona del equipo 
- Los commits describen el cambio concreto realizado
- Cada integrante trabaja desde su propia cuenta de GitHub

## Herramientas utilizadas para escribir este Readme 
https://www.aluracursos.com/blog/como-escribir-un-readme-increible-en-tu-github}
https://docs.github.com/es/get-started/writing-on-github/working-with-advanced-formatting/organizing-information-with-tables
https://docs.github.com/es/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams

## Créditos

Proyecto desarrollado por Diana Fuentes Godoy y Leslie Henríquez Cayuqueo (sección 004D) para la asignatura DSY1102 – Programación Orientada a Objetos. Docente: Arturo Vargas.
