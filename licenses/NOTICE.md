# Componentes de terceiros

| Componente | Licenca | Onde |
|---|---|---|
| coffee-gb (nucleo do emulador Game Boy), Tomasz Rekawek | MIT | `src/main/java/eu/rekawek/coffeegb/` (texto em `COFFEE-GB-LICENSE.txt`) |
| MCEF 2.1.6-1.21.1 | LGPL-2.1-only | `libs/` (ver `MCEF-NOTICE.txt`) |

Alteracoes no coffee-gb: apenas `memory/Bios.java`, para funcionar sem os boot ROMs originais
(que nao sao distribuidos; o jogo sempre inicia direto no cartucho).

Este mod nao inclui jogos (ROMs). Os arquivos de jogo sao fornecidos pelo proprio usuario.
