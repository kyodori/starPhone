package com.starphone.mod.emu.cores.gb;

import com.starphone.mod.emu.api.AudioSink;
import com.starphone.mod.emu.api.ConsoleType;
import com.starphone.mod.emu.api.EmulatorButton;
import com.starphone.mod.emu.api.EmulatorCore;
import eu.rekawek.coffeegb.core.ExecutionMode;
import eu.rekawek.coffeegb.core.Gameboy;
import eu.rekawek.coffeegb.core.Gameboy.GameboyConfiguration;
import eu.rekawek.coffeegb.core.events.EventBus;
import eu.rekawek.coffeegb.core.events.EventBusImpl;
import eu.rekawek.coffeegb.core.gpu.Display;
import eu.rekawek.coffeegb.core.joypad.Button;
import eu.rekawek.coffeegb.core.joypad.ButtonPressEvent;
import eu.rekawek.coffeegb.core.joypad.ButtonReleaseEvent;
import eu.rekawek.coffeegb.core.memory.cart.Rom;
import eu.rekawek.coffeegb.core.memory.cart.battery.BatteryStorage;
import eu.rekawek.coffeegb.core.serial.SerialEndpoint;
import eu.rekawek.coffeegb.core.sound.Sound;
import eu.rekawek.coffeegb.core.sound.StereoPcmConverter;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * Adaptador do emulador Game Boy / Game Boy Color (coffee-gb, licenca MIT) para o
 * contrato EmulatorCore. E aqui que mora todo o conhecimento sobre o coffee-gb.
 */
public final class GameBoyCore implements EmulatorCore {

    /** Quantidade de ciclos de relogio de um quadro do Game Boy (70224 = ~59,73 quadros/s). */
    private static final int TICKS_PER_FRAME = 70224;

    private static final Map<EmulatorButton, Button> BUTTONS = new EnumMap<>(EmulatorButton.class);
    static {
        BUTTONS.put(EmulatorButton.UP, Button.UP);
        BUTTONS.put(EmulatorButton.DOWN, Button.DOWN);
        BUTTONS.put(EmulatorButton.LEFT, Button.LEFT);
        BUTTONS.put(EmulatorButton.RIGHT, Button.RIGHT);
        BUTTONS.put(EmulatorButton.A, Button.A);
        BUTTONS.put(EmulatorButton.B, Button.B);
        BUTTONS.put(EmulatorButton.START, Button.START);
        BUTTONS.put(EmulatorButton.SELECT, Button.SELECT);
    }

    private final int[] argb = new int[ConsoleType.GAME_BOY.width() * ConsoleType.GAME_BOY.height()];

    private final int[] rgb = new int[argb.length];

    private Gameboy gameboy;
    private EventBus bus;
    private boolean closed;

    private volatile AudioSink audioSink = AudioSink.NONE;
    private volatile int sampleRate = 44100;
    private volatile int volume = 80;
    private StereoPcmConverter pcm = new StereoPcmConverter(44100);
    private byte[] pcmBuffer = new byte[0];

    @Override
    public ConsoleType console() {
        return ConsoleType.GAME_BOY;
    }

    @Override
    public void load(byte[] rom, LoadOptions options) throws IOException {
        Rom cartridge = new Rom(rom);
        GameboyConfiguration config = new GameboyConfiguration(cartridge);
        config.setExecutionMode(options.highAccuracy() ? ExecutionMode.ACCURACY : ExecutionMode.PERFORMANCE);
        if (options.savePath() != null) {
            config.setSupportBatterySave(true);
            config.setBatteryStorage(BatteryStorage.direct(options.savePath()), null);
        }
        gameboy = new Gameboy(config);
        bus = new EventBusImpl();
        bus.register(this::onDmgFrame, Display.DmgFrameReadyEvent.class);
        bus.register(this::onGbcFrame, Display.GbcFrameReadyEvent.class);
        bus.register(this::onSound, Sound.SoundSampleEvent.class);
        gameboy.init(bus, SerialEndpoint.NULL_ENDPOINT, null);
    }

    @Override
    public void setButton(EmulatorButton button, boolean pressed) {
        EventBus target = bus;
        Button mapped = BUTTONS.get(button);
        if (target == null || mapped == null) {
            return;
        }
        if (pressed) {
            target.post(new ButtonPressEvent(mapped));
        } else {
            target.post(new ButtonReleaseEvent(mapped));
        }
    }

    @Override
    public void runFrame() {
        gameboy.runTicks(TICKS_PER_FRAME);
    }

    @Override
    public int[] frame() {
        return argb;
    }

    @Override
    public void configureAudio(AudioSink sink, int sampleRate, int volume) {
        this.audioSink = sink == null ? AudioSink.NONE : sink;
        this.volume = Math.max(0, Math.min(100, volume));
        if (sampleRate != this.sampleRate) {
            this.sampleRate = sampleRate;
            this.pcm = new StereoPcmConverter(sampleRate);
        }
    }

    @Override
    public void flushSave() {
        // O coffee-gb grava o progresso (bateria) sozinho; aqui so garantimos no fechamento.
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (gameboy != null) {
            gameboy.stop();
            try {
                gameboy.close();
            } catch (Exception ignored) {
                // fechar nunca deve derrubar o jogo
            }
        }
    }

    private void onDmgFrame(Display.DmgFrameReadyEvent event) {
        // O Game Boy classico entrega indices de 0 a 3; aqui viram a paleta verde original.
        event.toRgb(rgb, Display.DmgFrameReadyEvent.COLORS);
        copyFrame(rgb, Math.min(rgb.length, event.pixels().length));
    }

    private void onGbcFrame(Display.GbcFrameReadyEvent event) {
        // O Game Boy Color entrega cores de 15 bits; aqui viram RGB com correcao de cor da tela.
        event.toRgb(rgb, true);
        copyFrame(rgb, Math.min(rgb.length, event.pixels().length));
    }

    private void copyFrame(int[] rgbPixels, int count) {
        for (int i = 0; i < count; i++) {
            argb[i] = 0xFF000000 | rgbPixels[i];
        }
    }

    private void onSound(Sound.SoundSampleEvent event) {
        AudioSink sink = audioSink;
        if (sink == AudioSink.NONE) {
            return;
        }
        int[] samples = event.buffer();
        int needed = pcm.maximumPcmBytes(samples.length / 2, event.clockSpec());
        if (pcmBuffer.length < needed) {
            pcmBuffer = new byte[needed];
        }
        int written = pcm.render(samples, event.clockSpec(), volume, false, pcmBuffer);
        if (written > 0) {
            sink.onAudio(pcmBuffer, written, sampleRate);
        }
    }
}
