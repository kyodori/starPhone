package com.starphone.mod.emu;

import com.starphone.mod.emu.api.AudioSink;
import com.starphone.mod.emu.api.EmulatorButton;
import com.starphone.mod.emu.api.EmulatorCore;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

/**
 * Uma partida em andamento. Roda o nucleo numa thread propria, separada do Minecraft, e
 * deixa o ultimo quadro pronto para o lado grafico ler quando quiser. O Minecraft nunca
 * espera pelo emulador, e o emulador nunca espera pelo Minecraft.
 */
public final class EmulationSession implements AutoCloseable {

    /** Duracao de um quadro do Game Boy: 70224 ciclos a 4,194304 MHz. */
    private static final long FRAME_NANOS = 70224L * 1_000_000_000L / 4_194_304L;

    private record ButtonChange(EmulatorButton button, boolean pressed) { }

    private final EmulatorCore core;
    private final Thread thread;
    private final Queue<ButtonChange> inputs = new ConcurrentLinkedQueue<>();
    private final AtomicReference<int[]> latestFrame = new AtomicReference<>();
    private final AtomicLong frameVersion = new AtomicLong();
    private final AtomicLong emulatedFrames = new AtomicLong();

    private volatile EmulationSettings settings;
    private volatile boolean running = true;
    private volatile boolean paused;
    private volatile Throwable failure;
    private int[] spareBuffer;

    EmulationSession(EmulatorCore core, EmulationSettings settings) {
        this.core = core;
        this.settings = settings;
        this.spareBuffer = new int[core.frame().length];
        this.thread = new Thread(this::loop, "Devora-Emulation-" + core.console().id());
        this.thread.setDaemon(true);
    }

    void start(AudioSink audio) {
        applyAudio(audio);
        thread.setPriority(settings.lowPower() ? Thread.MIN_PRIORITY : Thread.NORM_PRIORITY - 1);
        thread.start();
    }

    private AudioSink audioSink = AudioSink.NONE;

    private void applyAudio(AudioSink audio) {
        this.audioSink = audio == null ? AudioSink.NONE : audio;
        EmulationSettings s = settings;
        core.configureAudio(s.audioEnabled() ? audioSink : AudioSink.NONE, s.sampleRate(), s.volume());
    }

    /** Pressiona/solta um botao. Seguro de chamar de qualquer thread. */
    public void setButton(EmulatorButton button, boolean pressed) {
        inputs.add(new ButtonChange(button, pressed));
    }

    /** Solta todos os botoes (ex.: ao fechar o modo jogo, para nao ficar tecla "presa"). */
    public void releaseAllButtons() {
        for (EmulatorButton b : EmulatorButton.values()) {
            inputs.add(new ButtonChange(b, false));
        }
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean isPaused() {
        return paused;
    }

    public void updateSettings(EmulationSettings newSettings) {
        this.settings = newSettings;
        thread.setPriority(newSettings.lowPower() ? Thread.MIN_PRIORITY : Thread.NORM_PRIORITY - 1);
        // O audio so e reconfigurado na proxima mudanca de quadro, dentro da thread da emulacao.
        audioDirty = true;
    }

    private volatile boolean audioDirty;

    /** Ultimo quadro pronto (ARGB). Nao modificar. Pode ser null antes do primeiro quadro. */
    public int[] latestFrame() {
        return latestFrame.get();
    }

    /** Aumenta a cada quadro novo publicado; serve para o lado grafico saber se precisa atualizar. */
    public long frameVersion() {
        return frameVersion.get();
    }

    public long emulatedFrames() {
        return emulatedFrames.get();
    }

    public int width() {
        return core.console().width();
    }

    public int height() {
        return core.console().height();
    }

    public EmulationSettings settings() {
        return settings;
    }

    public boolean isRunning() {
        return running && thread.isAlive();
    }

    /** Erro que derrubou a emulacao, ou null se esta tudo bem. */
    public Throwable failure() {
        return failure;
    }

    private void loop() {
        try {
            long next = System.nanoTime();
            long counter = 0;
            while (running) {
                if (paused) {
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
                    next = System.nanoTime();
                    continue;
                }
                if (audioDirty) {
                    audioDirty = false;
                    applyAudio(audioSink);
                }
                ButtonChange change;
                while ((change = inputs.poll()) != null) {
                    core.setButton(change.button(), change.pressed());
                }

                core.runFrame();
                emulatedFrames.incrementAndGet();

                if (counter++ % (settings.effectiveFrameSkip() + 1L) == 0) {
                    publish(core.frame());
                }

                next += FRAME_NANOS;
                long wait = next - System.nanoTime();
                if (wait > 0) {
                    LockSupport.parkNanos(wait);
                } else if (wait < -TimeUnit.MILLISECONDS.toNanos(100)) {
                    // Computador nao deu conta: nao tenta "recuperar" o atraso de uma vez.
                    next = System.nanoTime();
                }
            }
        } catch (Throwable t) {
            failure = t;
        } finally {
            running = false;
            core.close();
        }
    }

    private void publish(int[] source) {
        int[] target = spareBuffer;
        System.arraycopy(source, 0, target, 0, target.length);
        spareBuffer = latestFrame.getAndSet(target);
        if (spareBuffer == null) {
            spareBuffer = new int[target.length];
        }
        frameVersion.incrementAndGet();
    }

    /** Para a emulacao, grava o progresso e libera tudo. Espera a thread terminar (ate 2 s). */
    @Override
    public void close() {
        running = false;
        LockSupport.unpark(thread);
        if (Thread.currentThread() != thread) {
            try {
                thread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
