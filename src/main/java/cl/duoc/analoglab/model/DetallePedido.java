package cl.duoc.analoglab.model;

import java.math.BigDecimal;

public class DetallePedido {

    private int idDetalle;
    private int idPedido;
    private int idServicio;
    private int cantidad;
    private BigDecimal subtotal;
    private String nombreServicio;
    private ServicioFotografico servicio;

    public DetallePedido() {
    }

    public DetallePedido(int idServicio, int cantidad, BigDecimal subtotal) {
        this(0, 0, idServicio, cantidad, subtotal, null);
    }

    public DetallePedido(
            int idDetalle,
            int idPedido,
            int idServicio,
            int cantidad,
            BigDecimal subtotal,
            String nombreServicio) {
        this.idDetalle = idDetalle;
        this.idPedido = idPedido;
        this.idServicio = idServicio;
        this.cantidad = cantidad;
        this.subtotal = subtotal;
        this.nombreServicio = nombreServicio;
    }

    public int getIdDetalle() {
        return idDetalle;
    }

    public void setIdDetalle(int idDetalle) {
        this.idDetalle = idDetalle;
    }

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
    }

    public int getIdServicio() {
        return idServicio;
    }

    public void setIdServicio(int idServicio) {
        this.idServicio = idServicio;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal calcularSubtotal(BigDecimal precioUnitario) {
        return calcularSubtotal(precioUnitario, cantidad);
    }

    public BigDecimal calcularSubtotal(BigDecimal precioUnitario, int unidades) {
        if (precioUnitario == null || precioUnitario.signum() < 0) {
            throw new IllegalArgumentException("El precio debe ser cero o mayor.");
        }
        if (unidades <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        }
        return precioUnitario.multiply(BigDecimal.valueOf(unidades));
    }

    public String getNombreServicio() {
        return nombreServicio;
    }

    public void setNombreServicio(String nombreServicio) {
        this.nombreServicio = nombreServicio;
    }

    public ServicioFotografico getServicio() {
        return servicio;
    }

    public void setServicio(ServicioFotografico servicio) {
        this.servicio = servicio;
        if (servicio != null) {
            this.idServicio = servicio.getIdServicio();
            this.nombreServicio = servicio.getNombre();
        }
    }
}
