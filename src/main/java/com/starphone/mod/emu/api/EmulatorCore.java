package com.starphone.mod.emu.api;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Contrato que todo nucleo de emulacao (Game Boy, GBA, NES...) precisa seguir.
 * O nucleo NAO conhece o Minecraft: so recebe jogo e botoes, e entrega imagem e audio.
 * Todos os metodos devem ser chamados da mesma thread (a da emulacao).
 */
public interface EmulatorCore extends AutoCloseable {

    ConsoleType console();

    /**
     * Carrega o jogo.
     *
     * @param rom     conteudo do arquivo do jogo
     * @param options onde guardar o progresso e se deve priorizar precisao ou velocidade
     */
    void load(byte[] rom, LoadOptions options) throws IOException;

    /**
     * Opcoes de carregamento.
     *
     * @param savePath     arquivo onde o progresso do jogo e guardado (pode ser null)
     * @param highAccuracy true = emulacao mais exata e mais pesada; false = modo rapido
     */
    record LoadOptions(Path savePath, boolean highAccuracy) { }

    /** Pressiona ou solta um botao. Deve ser chamado da thread da emulacao (a sessao cuida disso). */
    void setButton(EmulatorButton button, boolean pressed);

    /** Emula ate o proximo quadro de video ficar pronto. */
    void runFrame();

    /** Ultimo quadro pronto, em ARGB (0xAARRGGBB), tamanho largura x altura. Pertence ao nucleo. */
    int[] frame();

    /** Audio. Se sink for null o audio e descartado. Volume de 0 a 100. */
    void configureAudio(AudioSink sink, int sampleRate, int volume);

    /** Grava o progresso do jogo agora. */
    void flushSave();

    @Override
    void close();
}
