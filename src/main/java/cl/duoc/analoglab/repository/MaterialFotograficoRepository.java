package cl.duoc.analoglab.repository;

import cl.duoc.analoglab.model.MaterialFotografico;
import cl.duoc.analoglab.model.PeliculaBlancoNegro;
import cl.duoc.analoglab.model.PeliculaColor;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class MaterialFotograficoRepository {

    private static final List<String> ESTADOS_VALIDOS =
            List.of("Disponible", "En proceso", "Procesado");

    private final MaterialFotograficoDAO dao;

    public MaterialFotograficoRepository() {
        this(new MaterialFotograficoDAOImpl());
    }

    public MaterialFotograficoRepository(MaterialFotograficoDAO dao) {
        this.dao = dao;
    }

    public List<MaterialFotografico> findAll() throws SQLException {
        return dao.findAll();
    }

    public Optional<MaterialFotografico> findById(int idMaterial) throws SQLException {
        return dao.findById(idMaterial);
    }

    public int save(MaterialFotografico material) throws SQLException {
        validate(material);
        return dao.save(material);
    }

    public boolean update(MaterialFotografico material) throws SQLException {
        validate(material);
        return dao.update(material);
    }

    public boolean delete(int idMaterial) throws SQLException {
        if (idMaterial <= 0) {
            throw new IllegalArgumentException("Selecciona un material válido.");
        }
        return dao.delete(idMaterial);
    }

    private void validate(MaterialFotografico material) {
        if (material == null) {
            throw new IllegalArgumentException("Los datos del material son obligatorios.");
        }
        if (material.getMarca() == null || material.getMarca().isBlank()) {
            throw new IllegalArgumentException("La marca no puede quedar vacía.");
        }
        if (material.getFormato() == null) {
            throw new IllegalArgumentException("Selecciona un formato de película.");
        }
        if (material.getSensibilidadISO() <= 0) {
            throw new IllegalArgumentException("La sensibilidad ISO debe ser mayor a cero.");
        }
        if (material.getNumeroExposiciones() <= 0) {
            throw new IllegalArgumentException("El número de exposiciones debe ser mayor a cero.");
        }
        if (!ESTADOS_VALIDOS.contains(material.getEstado())) {
            throw new IllegalArgumentException("Selecciona un estado válido para el material.");
        }
        if (material instanceof PeliculaColor color
                && (isBlank(color.getProcesoColor()) || isBlank(color.getPerfilColor()))) {
            throw new IllegalArgumentException(
                    "El proceso y el perfil de color son obligatorios.");
        }
        if (material instanceof PeliculaBlancoNegro blancoNegro
                && (isBlank(blancoNegro.getTipoEmulsion())
                || isBlank(blancoNegro.getReveladorRecomendado()))) {
            throw new IllegalArgumentException(
                    "El tipo de emulsión y el revelador recomendado son obligatorios.");
        }
        if (!(material instanceof PeliculaColor)
                && !(material instanceof PeliculaBlancoNegro)) {
            throw new IllegalArgumentException("Selecciona un tipo de película reconocido.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
