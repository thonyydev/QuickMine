# Vídeos e GIFs de demonstração

Gravação automática das cenas de demonstração do QuickMine, para o CurseForge, o README e o Instagram.

## Requisitos

- Windows com PowerShell 7.
- JDK 21 no `JAVA_HOME`: `$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"`.
- `ffmpeg` no `PATH`, testado com a 8.0.1. Para instalar: `winget install Gyan.FFmpeg`.

## Como rodar

```powershell
./tools/demo/record.ps1 -Scene hero                    # uma cena
./tools/demo/record.ps1 -Scene all -FramesPerTick 3    # todas, a 60 fps
./tools/demo/record.ps1 -Scene hero -SkipRecord -Captions
```

O script abre o cliente de demo do Fabric (`:fabric:runDemo`), grava as cenas e fecha o jogo sozinho. Depois gera os vídeos.

Parâmetros:
- `-Scene`: `all` ou uma lista separada por vírgulas, como `hero,preview`.
- `-FramesPerTick`: frames por tick do jogo.
  - `1` grava a 20 fps (o padrão).
  - `3` grava a 60 fps, que deixa o MP4 e o Reels mais suaves. O GIF continua em até 20 fps.
- `-Captions`: liga as legendas definidas na cena.
- `-SkipRecord`: só refaz os vídeos a partir dos frames que já existem.

Para só gravar, sem o ffmpeg: `./gradlew :fabric:runDemo -PdemoScene=hero -PdemoFramesPerTick=1`.

## Saídas

- `docs/media/<cena>.mp4`: 1280x720, H.264, yuv420p, CRF 18.
- `docs/media/<cena>.gif`: 720 px de largura, 20 fps, em loop, até 8 MB. Se passar disso, o script reduz o fps e depois a largura.
- `docs/media/<cena>-reels.mp4`: 1080x1920. O vídeo fica centralizado sobre um fundo desfocado da própria cena.
- Uma cena com duas variantes (`vanilla-vs-quickmine`) vira um vídeo lado a lado, com os rótulos "Vanilla" e "QuickMine". No Reels, os dois ficam empilhados.

Os arquivos intermediários ficam em `build/`, fora do git:
- os frames, em `build/demo-frames/<cena>/`, com um `meta.json`;
- o log do jogo, em `build/demo-frames/run.log`.

O mundo de demo fica em `fabric/run-demo/`, também fora do git.

## Como funciona

- **Fora do jar.** O código fica no source set `demo` (`fabric/src/demo`), um mod próprio (`quickmine_demo`) que só entra no classpath do `runDemo`. O `build` não empacota nada dele.
- **Mundo.** O mundo `quickmine-demo` é criado na primeira execução:
  - uma camada de grama em y = -64 sobre o vazio;
  - seed fixa e modo pacífico;
  - cada cena é montada em criativo e só depois passa para sobrevivência.
- **Cena limpa.** Meio-dia fixo, sem chuva, mobs, nuvens, toasts nem som. FOV 70, GUI scale 3 (a maior permitida em 720p), framebuffer de 1280x720 exatos.
- **Ticks e frames.** Cada passo da gravação faz, nesta ordem:
  1. roda `/tick step 1` com o mundo em `/tick freeze`;
  2. roda exatamente 1 tick do servidor e 1 tick do cliente;
  3. renderiza `FramesPerTick` frames com o partialTick fixo.

  O log registra a contagem de ticks do cliente e do servidor, e a gravação falha se elas não baterem com a duração.
- **Jogador real.** O roteiro só aperta teclas (`KeyMapping`), então prévia, rachaduras, drops e durabilidade passam pelo fluxo normal do jogo.
- **Entrada real ignorada.** Mouse e teclado de verdade não têm efeito durante a gravação, e a janela pode ficar em segundo plano.

## Criar uma cena

Crie um JSON em `fabric/src/demo/resources/demo/scenes/`. O jeito mais fácil é copiar o `hero.json`. O nome do arquivo é o nome da cena.

Campos:
- `duration`: quantos ticks gravar (20 por segundo).
- `hud`: partes do HUD que ficam visíveis. As opções são `crosshair`, `hotbar`, `bars` (vida, fome e XP), `actionbar` (mensagens da barra de ação, como o aviso do Tool Protection) e `quickmine` (contagem e mensagem do QuickMine). O resto fica sempre escondido.
- `hand`: se a mão com a ferramenta aparece.
- `tool`: item do slot 1, no formato do `/item`. O padrão é uma picareta de netherite com Eficiência V.
- `player`: posição `x`, `y`, `z`. O chão fica em y = -63.
- `setup`: comandos que montam a cena. Eles rodam depois que a área entre x -16..16, y -63..-40 e z -8..24 é limpa.
- `camera`: lista de `{tick, yaw, pitch}`. Entre um ponto e outro, a câmera se move com suavização.
  - Um ponto só deixa a câmera parada.
  - `yaw` 0 olha para o sul (+z). `pitch` negativo olha para cima.
- `script`: lista de ações por tick:
  - `{"tick": 20, "press": "quickmine"}`;
  - `{"tick": 40, "press": "attack"}`;
  - `{"tick": 50, "release": "attack"}`;
  - `{"tick": 30, "command": "..."}`;
  - qualquer ação pode levar `"variant"`, para valer só numa das variantes.
- `variants`: grava a cena uma vez para cada variante, por exemplo `["vanilla", "quickmine"]`.
- `captions`: lista de `{from, to, text}`, em ticks, usada com `-Captions`. Use `"top": true` para pôr a legenda no alto, quando a parte de baixo mostra a hotbar.
- `sideBySideCrop` (cenas com variantes): largura do recorte central de cada gravação no lado a lado. Com `640`, o par sai em 1280x720.
- `gifWidth`: largura do GIF desta cena (o padrão é 720).
- `zoom`: `{from, x, y, w, h}`. A partir do tick `from`, corta para esse retângulo do frame de 1280x720 e amplia sem suavizar. Use proporção 16:9, como `320x180`.

Dicas:
- O alcance é de 4,5 blocos. Deixe o bloco atrás do alvo fora do alcance, ou faça dele parte do veio. Assim, depois da quebra, a prévia não acende a parede de trás.
- O log mostra `Target ... broken on the client at tick N`, que ajuda a acertar o tempo do roteiro.
- Barra de durabilidade: ela tem 13 px e arredonda. Para a barra mexer de forma visível, a cena `durability` usa o componente `max_damage` baixo.
- Câmera em movimento deixa o GIF bem maior, porque cada frame muda inteiro. Para o GIF do README, prefira a câmera parada.
