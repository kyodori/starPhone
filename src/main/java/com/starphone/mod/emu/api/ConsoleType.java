package com.starphone.mod.emu.api;

import java.util.List;

/**
 * Consoles que o gerenciador de emulacao conhece. Para adicionar um console novo
 * (GBA, NES, SNES...), basta incluir uma entrada aqui e registrar um EmulatorCore
 * para ela no EmulationManager.
 */
public enum ConsoleType {
    GAME_BOY("game_boy", "Game Boy", 160, 144, List.of("gb", "gbc"));

    private final String id;
    private final String displayName;
    private final int width;
    private final int height;
    private final List<String> romExtensions;

    ConsoleType(String id, String displayName, int width, int height, List<String> romExtensions) {
        this.id = id;
        this.displayName = displayName;
        this.width = width;
        this.height = height;
        this.romExtensions = romExtensions;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    /** Largura nativa da tela, em pixels. */
    public int width() { return width; }
    /** Altura nativa da tela, em pixels. */
    public int height() { return height; }
    /** Extensoes de arquivo de jogo aceitas (minusculas, sem ponto). */
    public List<String> romExtensions() { return romExtensions; }
}
