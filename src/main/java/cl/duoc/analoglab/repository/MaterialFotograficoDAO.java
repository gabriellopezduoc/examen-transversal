package cl.duoc.analoglab.repository;

import cl.duoc.analoglab.model.MaterialFotografico;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface MaterialFotograficoDAO {

    List<MaterialFotografico> findAll() throws SQLException;

    Optional<MaterialFotografico> findById(int idMaterial) throws SQLException;

    int save(MaterialFotografico material) throws SQLException;

    boolean update(MaterialFotografico material) throws SQLException;

    boolean delete(int idMaterial) throws SQLException;
}
