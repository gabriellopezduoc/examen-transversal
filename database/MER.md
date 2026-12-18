# Modelo entidad-relación de AnalogLab

El diagrama representa las siete tablas del esquema `analoglab`. Cada rollo se registra una sola vez y puede quedar asociado, como máximo, a un pedido. Los servicios solicitados se guardan en la tabla de detalle.

```mermaid
erDiagram
    CLIENTE ||--o{ PEDIDO : solicita
    MATERIAL_FOTOGRAFICO ||--o| PEDIDO : se_asigna
    MATERIAL_FOTOGRAFICO ||--o| PELICULA_COLOR : especializa
    MATERIAL_FOTOGRAFICO ||--o| PELICULA_BLANCO_NEGRO : especializa
    PEDIDO ||--o{ DETALLE_PEDIDO : incluye
    SERVICIO_FOTOGRAFICO ||--o{ DETALLE_PEDIDO : aparece_en

    CLIENTE {
        int id_cliente PK
        varchar nombre
        varchar telefono
        varchar correo
    }

    MATERIAL_FOTOGRAFICO {
        int id_material PK
        varchar marca
        enum formato
        int sensibilidad_iso
        int numero_exposiciones
        enum estado
        enum tipo_material
    }

    PELICULA_COLOR {
        int id_material PK, FK
        varchar proceso_color
        varchar perfil_color
    }

    PELICULA_BLANCO_NEGRO {
        int id_material PK, FK
        varchar tipo_emulsion
        varchar revelador_recomendado
    }

    PEDIDO {
        int id_pedido PK
        int id_cliente FK
        int id_material FK, UK
        date fecha_recepcion
        date fecha_entrega
        enum estado
        varchar observaciones
    }

    SERVICIO_FOTOGRAFICO {
        int id_servicio PK
        varchar nombre UK
        varchar descripcion
        decimal precio
    }

    DETALLE_PEDIDO {
        int id_detalle PK
        int id_pedido FK
        int id_servicio FK
        int cantidad
        decimal subtotal
    }
```

`UK` identifica una clave única. `pedido.id_material` evita que un mismo rollo quede vinculado a más de un pedido; las tablas de película comparten la clave del material general para representar la especialización.
