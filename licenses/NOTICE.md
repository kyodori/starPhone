# Componentes de terceiros

| Componente | Licenca | Onde |
|---|---|---|
| coffee-gb (nucleo do emulador Game Boy), Tomasz Rekawek | MIT | `src/main/java/eu/rekawek/coffeegb/` (texto em `COFFEE-GB-LICENSE.txt`) |
| MCEF 2.1.6-1.21.1 | LGPL-2.1-only | `libs/` (ver `MCEF-NOTICE.txt`) |

Alteracoes no coffee-gb:
- `memory/Bios.java`: funciona sem os boot ROMs originais (que nao sao distribuidos; o jogo sempre inicia direto no cartucho).
- `memory/cart/Rom.java` e `SevenZArchiveWorker.java`: nome do metodo `setMaxMemoryLimitKb`, para casar com o commons-compress 1.26.0 que o Minecraft fornece.

Este mod nao inclui jogos (ROMs). Os arquivos de jogo sao fornecidos pelo proprio usuario.
