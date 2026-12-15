package com.starphone.mod.emu;

import com.starphone.mod.emu.api.AudioSink;
import com.starphone.mod.emu.api.ConsoleType;
import com.starphone.mod.emu.api.EmulatorCore;
import com.starphone.mod.emu.cores.gb.GameBoyCore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Gerenciador central de emulacao. Sabe qual nucleo cuida de qual console e controla a
 * partida atual. Para suportar um console novo: crie um EmulatorCore e registre aqui.
 */
public final class EmulationManager {

    private static final EmulationManager INSTANCE = new EmulationManager();

    public static EmulationManager get() {
        return INSTANCE;
    }

    private final Map<ConsoleType, Supplier<EmulatorCore>> cores = new EnumMap<>(ConsoleType.class);
    private EmulationSession current;

    private EmulationManager() {
        register(ConsoleType.GAME_BOY, GameBoyCore::new);
    }

    /** Registra (ou troca) o nucleo responsavel por um console. */
    public synchronized void register(ConsoleType console, Supplier<EmulatorCore> factory) {
        cores.put(console, factory);
    }

    public synchronized boolean supports(ConsoleType console) {
        return cores.containsKey(console);
    }

    /**
     * Inicia uma partida. Se ja existe uma, ela e encerrada (e o progresso gravado) antes.
     *
     * @param romFile  arquivo do jogo
     * @param savePath onde guardar o progresso (null = nao guarda)
     */
    public synchronized EmulationSession start(ConsoleType console, Path romFile, Path savePath,
                                               EmulationSettings settings, AudioSink audio,
                                               boolean highAccuracy) throws IOException {
        Supplier<EmulatorCore> factory = cores.get(console);
        if (factory == null) {
            throw new IllegalArgumentException("Nenhum nucleo registrado para " + console.displayName());
        }
        stop();
        byte[] rom = Files.readAllBytes(romFile);
        if (savePath != null && savePath.getParent() != null) {
            Files.createDirectories(savePath.getParent());
        }
        EmulatorCore core = factory.get();
        try {
            core.load(rom, new EmulatorCore.LoadOptions(savePath, highAccuracy));
        } catch (IOException | RuntimeException e) {
            core.close();
            throw e;
        }
        EmulationSession session = new EmulationSession(core, settings);
        session.start(audio);
        current = session;
        return session;
    }

    public synchronized Optional<EmulationSession> current() {
        if (current != null && !current.isRunning()) {
            return Optional.empty();
        }
        return Optional.ofNullable(current);
    }

    /** Encerra a partida atual, se houver. */
    public synchronized void stop() {
        if (current != null) {
            current.close();
            current = null;
        }
    }
}
