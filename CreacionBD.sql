-- Conservamos este nombre para quienes ya usaban el script anterior.
CREATE DATABASE IF NOT EXISTS analoglab
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_as_ci;
USE analoglab;

CREATE TABLE IF NOT EXISTS cliente (
    id_cliente INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    telefono VARCHAR(20),
    correo VARCHAR(120)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS material_fotografico (
    id_material INT AUTO_INCREMENT PRIMARY KEY,
    marca VARCHAR(80) NOT NULL,
    formato ENUM('MM35', 'MM120') NOT NULL,
    sensibilidad_iso INT NOT NULL,
    numero_exposiciones INT NOT NULL,
    estado ENUM('Disponible', 'En proceso', 'Procesado') NOT NULL DEFAULT 'Disponible',
    tipo_material ENUM('PeliculaColor', 'PeliculaBlancoNegro') NOT NULL,
    CONSTRAINT chk_material_iso CHECK (sensibilidad_iso > 0),
    CONSTRAINT chk_material_exposiciones CHECK (numero_exposiciones > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS pelicula_color (
    id_material INT PRIMARY KEY,
    proceso_color VARCHAR(45) NOT NULL,
    perfil_color VARCHAR(45) NOT NULL,
    CONSTRAINT fk_color_material FOREIGN KEY (id_material)
        REFERENCES material_fotografico(id_material)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS pelicula_blanco_negro (
    id_material INT PRIMARY KEY,
    tipo_emulsion VARCHAR(45) NOT NULL,
    revelador_recomendado VARCHAR(80) NOT NULL,
    CONSTRAINT fk_bn_material FOREIGN KEY (id_material)
        REFERENCES material_fotografico(id_material)
        ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS pedido (
    id_pedido INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NOT NULL,
    id_material INT NOT NULL,
    fecha_recepcion DATE NOT NULL,
    fecha_entrega DATE,
    estado ENUM('RECIBIDO', 'EN_PROCESO', 'LISTO', 'ENTREGADO')
        NOT NULL DEFAULT 'RECIBIDO',
    observaciones VARCHAR(255),
    CONSTRAINT uq_pedido_material UNIQUE (id_material),
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (id_cliente)
        REFERENCES cliente(id_cliente)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_pedido_material FOREIGN KEY (id_material)
        REFERENCES material_fotografico(id_material)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_fechas_pedido CHECK (
        fecha_entrega IS NULL OR fecha_entrega >= fecha_recepcion
    )
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS servicio_fotografico (
    id_servicio INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    precio DECIMAL(10, 2) NOT NULL,
    CONSTRAINT chk_precio_servicio CHECK (precio >= 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS detalle_pedido (
    id_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    id_servicio INT NOT NULL,
    cantidad INT NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    CONSTRAINT uq_detalle_servicio UNIQUE (id_pedido, id_servicio),
    CONSTRAINT chk_cantidad_detalle CHECK (cantidad > 0),
    CONSTRAINT chk_subtotal_detalle CHECK (subtotal >= 0),
    CONSTRAINT fk_detalle_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido(id_pedido)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_detalle_servicio FOREIGN KEY (id_servicio)
        REFERENCES servicio_fotografico(id_servicio)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB;
