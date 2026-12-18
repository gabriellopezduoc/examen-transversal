USE analoglab;

INSERT INTO servicio_fotografico (nombre, descripcion, precio)
VALUES
    ('Revelado C-41', 'Revelado de película color', 6500.00),
    ('Revelado blanco y negro', 'Revelado de película monocromática', 8000.00),
    ('Digitalización', 'Escaneo digital de negativos', 5000.00)
ON DUPLICATE KEY UPDATE
    descripcion = VALUES(descripcion),
    precio = VALUES(precio);
