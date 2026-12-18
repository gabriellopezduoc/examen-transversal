package cl.duoc.analoglab.repository;

import cl.duoc.analoglab.model.FormatoPelicula;
import cl.duoc.analoglab.model.MaterialFotografico;
import cl.duoc.analoglab.model.PeliculaBlancoNegro;
import cl.duoc.analoglab.model.PeliculaColor;
import cl.duoc.analoglab.model.Procesable;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MaterialFotograficoRepositoryTest {

    @Test
    void rejectsMaterialWithoutBrand() {
        MaterialFotograficoRepository repository =
                new MaterialFotograficoRepository(new InMemoryMaterialDAO());
        MaterialFotografico material = new PeliculaColor(
                0, " ", FormatoPelicula.MM35, 400, 36,
                "Disponible", "C-41", "Color");

        assertThrows(IllegalArgumentException.class, () -> repository.save(material));
    }

    @Test
    void rejectsInvalidSensitivity() {
        MaterialFotograficoRepository repository =
                new MaterialFotograficoRepository(new InMemoryMaterialDAO());
        MaterialFotografico material = new PeliculaColor(
                0, "Kodak", FormatoPelicula.MM35, 0, 36,
                "Disponible", "C-41", "Color");

        assertThrows(IllegalArgumentException.class, () -> repository.save(material));
    }

    @Test
    void savesValidTypedFilm() throws SQLException {
        InMemoryMaterialDAO dao = new InMemoryMaterialDAO();
        MaterialFotograficoRepository repository = new MaterialFotograficoRepository(dao);
        MaterialFotografico material = new PeliculaColor(
                0, "Kodak", FormatoPelicula.MM35, 400, 36,
                "Disponible", "C-41", "Portra");

        assertEquals(42, repository.save(material));
        assertEquals(1, dao.savedCount);
    }

    @Test
    void filmSubtypesExposeDifferentRevealProcesses() {
        MaterialFotografico color = new PeliculaColor(
                1, "Kodak", FormatoPelicula.MM35, 400, 36,
                "Disponible", "C-41", "Color");
        MaterialFotografico blancoNegro = new PeliculaBlancoNegro(
                2, "Ilford", FormatoPelicula.MM35, 100, 36,
                "Disponible", "Pancromática", "D-76");

        assertEquals("C-41", color.obtenerTipoRevelado());
        assertEquals("Blanco y negro", blancoNegro.obtenerTipoRevelado());
        assertEquals("D-76", ((Procesable) blancoNegro).obtenerProcesoRevelado());
    }

    private static final class InMemoryMaterialDAO implements MaterialFotograficoDAO {
        private int savedCount;

        @Override
        public List<MaterialFotografico> findAll() {
            return List.of();
        }

        @Override
        public Optional<MaterialFotografico> findById(int idMaterial) {
            return Optional.empty();
        }

        @Override
        public int save(MaterialFotografico material) {
            savedCount++;
            return 42;
        }

        @Override
        public boolean update(MaterialFotografico material) {
            return false;
        }

        @Override
        public boolean delete(int idMaterial) {
            return false;
        }
    }
}
