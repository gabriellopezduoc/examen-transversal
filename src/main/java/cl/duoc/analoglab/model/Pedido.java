package cl.duoc.analoglab.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Pedido {

    private int idPedido;
    private int idCliente;
    private int idMaterial;
    private Cliente cliente;
    private MaterialFotografico material;
    private LocalDate fechaRecepcion;
    private LocalDate fechaEntrega;
    private EstadoPedido estado;
    private String observaciones;
    private DetallePedido detallePedido;

    public Pedido() {
    }

    public Pedido(
            int idCliente,
            LocalDate fechaRecepcion,
            LocalDate fechaEntrega,
            EstadoPedido estado,
            String observaciones) {
        this(0, idCliente, 0, fechaRecepcion, fechaEntrega, estado, observaciones, null);
    }

    public Pedido(
            int idCliente,
            int idMaterial,
            LocalDate fechaRecepcion,
            LocalDate fechaEntrega,
            EstadoPedido estado,
            String observaciones,
            DetallePedido detallePedido) {
        this(0, idCliente, idMaterial, fechaRecepcion, fechaEntrega,
                estado, observaciones, detallePedido);
    }

    public Pedido(
            int idPedido,
            int idCliente,
            int idMaterial,
            LocalDate fechaRecepcion,
            LocalDate fechaEntrega,
            EstadoPedido estado,
            String observaciones,
            DetallePedido detallePedido) {
        this.idPedido = idPedido;
        this.idCliente = idCliente;
        this.idMaterial = idMaterial;
        this.fechaRecepcion = fechaRecepcion;
        this.fechaEntrega = fechaEntrega;
        this.estado = estado;
        this.observaciones = observaciones;
        this.detallePedido = detallePedido;
    }

    public Pedido(
            int idPedido,
            int idCliente,
            LocalDate fechaRecepcion,
            LocalDate fechaEntrega,
            EstadoPedido estado,
            String observaciones) {
        this(idPedido, idCliente, 0, fechaRecepcion, fechaEntrega, estado, observaciones, null);
    }

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(int idCliente) {
        this.idCliente = idCliente;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
        if (cliente != null) {
            this.idCliente = cliente.getIdCliente();
        }
    }

    public int getIdMaterial() {
        return idMaterial;
    }

    public void setIdMaterial(int idMaterial) {
        this.idMaterial = idMaterial;
    }

    public MaterialFotografico getMaterial() {
        return material;
    }

    public void setMaterial(MaterialFotografico material) {
        this.material = material;
        if (material != null) {
            this.idMaterial = material.getIdMaterial();
        }
    }

    public LocalDate getFechaRecepcion() {
        return fechaRecepcion;
    }

    public void setFechaRecepcion(LocalDate fechaRecepcion) {
        this.fechaRecepcion = fechaRecepcion;
    }

    public LocalDate getFechaEntrega() {
        return fechaEntrega;
    }

    public void setFechaEntrega(LocalDate fechaEntrega) {
        this.fechaEntrega = fechaEntrega;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public void setEstado(EstadoPedido estado) {
        this.estado = estado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public DetallePedido getDetallePedido() {
        return detallePedido;
    }

    public void setDetallePedido(DetallePedido detallePedido) {
        this.detallePedido = detallePedido;
    }
}
