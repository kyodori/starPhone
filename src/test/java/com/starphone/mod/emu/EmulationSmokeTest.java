package com.starphone.mod.emu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starphone.mod.emu.api.ConsoleType;
import com.starphone.mod.emu.api.EmulatorButton;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Teste de ponta a ponta do sistema de emulacao, sem o Minecraft: carrega um jogo minimo de
 * Game Boy feito a mao, roda no emulador de verdade e confere imagem, botoes, audio e save.
 */
class EmulationSmokeTest {

    @TempDir
    Path dir;

    @AfterEach
    void cleanup() {
        EmulationManager.get().stop();
    }

    /**
     * Jogo de teste (MBC1 + RAM + bateria): desenha listras na tela, grava 0x42 na RAM do
     * cartucho e fica copiando o estado dos botoes para a RAM (endereco A000 = direcional,
     * A001 = botoes). Botao apertado le como 0.
     */
    static byte[] testRom() {
        byte[] rom = new byte[0x8000];
        int[] entry = {0x00, 0xC3, 0x50, 0x01};
        for (int i = 0; i < entry.length; i++) {
            rom[0x100 + i] = (byte) entry[i];
        }
        String logo = "CEED6666CC0D000B03730083000C000D0008111F8889000EDCCC6EE6DDDDD999BBBB67636E0EECCCDDDC999FBBB9333E";
        for (int i = 0; i < 48; i++) {
            rom[0x104 + i] = (byte) Integer.parseInt(logo.substring(i * 2, i * 2 + 2), 16);
        }
        byte[] title = "DEVORATEST".getBytes();
        System.arraycopy(title, 0, rom, 0x134, title.length);
        rom[0x147] = 0x03; // MBC1 + RAM + BATTERY
        rom[0x149] = 0x02; // 8 KB de RAM
        int checksum = 0;
        for (int i = 0x134; i < 0x14D; i++) {
            checksum = (checksum - (rom[i] & 0xFF) - 1) & 0xFF;
        }
        rom[0x14D] = (byte) checksum;
        int[] program = {
            0x3E, 0x0A, 0xEA, 0x00, 0x00,
            0x3E, 0x42, 0xEA, 0x02, 0xA0,
            0xAF, 0xE0, 0x40,
            0x21, 0x00, 0x80, 0x06, 0x08,
            0x3E, 0xF0, 0x22, 0xAF, 0x22, 0x05, 0x20, 0xF8,
            0x3E, 0xE4, 0xE0, 0x47,
            0x3E, 0x91, 0xE0, 0x40,
            0x3E, 0x20, 0xE0, 0x00, 0xF0, 0x00, 0xF0, 0x00, 0xE6, 0x0F, 0xEA, 0x00, 0xA0,
            0x3E, 0x10, 0xE0, 0x00, 0xF0, 0x00, 0xF0, 0x00, 0xE6, 0x0F, 0xEA, 0x01, 0xA0,
            0x18, 0xE4
        };
        for (int i = 0; i < program.length; i++) {
            rom[0x150 + i] = (byte) program[i];
        }
        return rom;
    }

    private static void waitUntil(java.util.function.BooleanSupplier condition, String what) throws InterruptedException {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Tempo esgotado esperando: " + what);
            }
            Thread.sleep(10);
        }
    }

    private void runEndToEnd(boolean highAccuracy) throws Exception {
        Path rom = dir.resolve("teste.gb");
        Path save = dir.resolve("saves/teste.sav");
        Files.write(rom, testRom());
        AtomicLong audioBytes = new AtomicLong();

        EmulationSession session = EmulationManager.get().start(
                ConsoleType.GAME_BOY, rom, save, EmulationSettings.DEFAULT,
                (pcm, length, sampleRate) -> audioBytes.addAndGet(length), highAccuracy);

        waitUntil(() -> session.frameVersion() >= 5, "primeiros quadros de video");
        assertNull(session.failure(), "a emulacao nao deve falhar");

        // A imagem tem que ser a que o jogo desenhou (duas cores, em listras).
        int[] frame = session.latestFrame();
        assertNotNull(frame);
        assertEquals(160 * 144, frame.length);
        Set<Integer> colors = new HashSet<>();
        for (int pixel : frame) {
            colors.add(pixel);
        }
        assertEquals(Set.of(0xFFE6F8DA, 0xFF99C886), colors);

        // Aperta "direita" e espera o jogo perceber.
        session.setButton(EmulatorButton.RIGHT, true);
        long target = session.emulatedFrames() + 10;
        waitUntil(() -> session.emulatedFrames() >= target, "jogo ler o botao");

        waitUntil(() -> audioBytes.get() > 0, "audio");

        EmulationManager.get().stop();
        assertTrue(Files.exists(save), "o progresso deve ser gravado");
        byte[] ram = Files.readAllBytes(save);
        assertEquals(8192, ram.length);
        assertEquals(0x42, ram[2] & 0xFF, "dado gravado pelo jogo");
        assertEquals(0x0E, ram[0] & 0xFF, "direita apertada (bit 0 em zero)");
        assertEquals(0x0F, ram[1] & 0xFF, "nenhum botao de acao apertado");
    }

    @Test
    void gameBoyFastMode() throws Exception {
        runEndToEnd(false);
    }

    @Test
    void gameBoyAccurateMode() throws Exception {
        runEndToEnd(true);
    }

    @Test
    void saveIsLoadedBackOnNextRun() throws Exception {
        Path rom = dir.resolve("teste.gb");
        Path save = dir.resolve("teste.sav");
        Files.write(rom, testRom());
        byte[] previous = new byte[8192];
        previous[100] = 0x7A;
        Files.write(save, previous);

        EmulationSession session = EmulationManager.get().start(
                ConsoleType.GAME_BOY, rom, save, EmulationSettings.DEFAULT, null, false);
        waitUntil(() -> session.frameVersion() >= 5, "quadros");
        EmulationManager.get().stop();

        byte[] after = Files.readAllBytes(save);
        assertEquals(0x7A, after[100] & 0xFF, "progresso antigo preservado");
        assertEquals(0x42, after[2] & 0xFF, "novo dado gravado por cima");
    }

    @Test
    void invalidRomIsRejected() throws IOException {
        Path rom = dir.resolve("lixo.gb");
        Files.write(rom, new byte[]{1, 2, 3});
        assertThrows(Exception.class, () -> EmulationManager.get().start(
                ConsoleType.GAME_BOY, rom, null, EmulationSettings.DEFAULT, null, false));
        assertTrue(EmulationManager.get().current().isEmpty());
    }

    @Test
    void settingsAreClamped() {
        EmulationSettings s = new EmulationSettings(99, true, 500, 12345, true);
        assertEquals(5, s.frameSkip());
        assertEquals(100, s.volume());
        assertEquals(44100, s.sampleRate());
        assertEquals(5, s.effectiveFrameSkip());
        assertEquals(2, new EmulationSettings(0, true, 50, 44100, true).effectiveFrameSkip());
        assertArrayEquals(new String[]{"gb", "gbc"}, ConsoleType.GAME_BOY.romExtensions().toArray(new String[0]));
    }
}
