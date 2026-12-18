package ru.course.ricegame;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.service.MapGenerator;
import ru.course.ricegame.service.SaveLoadService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveLoadServiceTest {

    @Test
    void loadGarbageFileShouldThrowIOException(@TempDir Path tempDir) throws IOException {
        File file = tempDir.resolve("garbage.json").toFile();
        Files.writeString(file.toPath(), "это не JSON");

        SaveLoadService service = new SaveLoadService();

        assertThrows(IOException.class, () -> service.load(file));
    }

    @Test
    void loadMissingFileShouldThrowIOException(@TempDir Path tempDir) {
        File file = tempDir.resolve("missing.json").toFile();

        SaveLoadService service = new SaveLoadService();

        assertThrows(IOException.class, () -> service.load(file));
    }

    @Test
    void loadSaveWithoutMapShouldThrowIOException(@TempDir Path tempDir) throws IOException {
        File file = tempDir.resolve("empty.json").toFile();
        Files.writeString(file.toPath(), "{}");

        SaveLoadService service = new SaveLoadService();

        assertThrows(IOException.class, () -> service.load(file));
    }

    @Test
    void roundTripShouldPreserveCellDetails(@TempDir Path tempDir) throws IOException {
        GameState state = MapGenerator.newGame(8, 8, 42L);

        MapCell cell = state.map.getCell(3, 3);
        cell.modifier = CellModifier.GOLD_VEIN;
        cell.fortLevel = 2;
        cell.wateredDays = 2;
        cell.house = true;

        File file = tempDir.resolve("details.json").toFile();

        SaveLoadService service = new SaveLoadService();
        service.save(state, file);

        GameState loaded = service.load(file);
        MapCell restored = loaded.map.getCell(3, 3);

        assertEquals(CellModifier.GOLD_VEIN, restored.modifier);
        assertEquals(2, restored.fortLevel);
        assertEquals(2, restored.wateredDays);
        assertTrue(restored.house);
        assertEquals(state.map.countTerritories(Owner.PLAYER),
                loaded.map.countTerritories(Owner.PLAYER));
    }
}
