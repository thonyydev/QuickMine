# CLAUDE.md

Este arquivo fornece orientações ao Claude Code (claude.ai/code) ao trabalhar com o código deste repositório.

## Projeto

QuickMine é um mod de Minecraft de vein miner (segure uma tecla enquanto minera para quebrar toda a veia de minério conectada). É um projeto Architectury multi-loader para Minecraft 1.21.8 (Java 21), com builds para Fabric e NeoForge a partir de um único módulo `common` compartilhado. As versões ficam no `gradle.properties` da raiz (`minecraft_version`, `mod_version`, `fabric_loader_version`, `neoforge_version`, `architectury_api_version`). É um repositório git com um branch por versão do Minecraft (hoje só `1.21.8`); correções devem ser levadas para os outros branches de versão quando existirem. O `.env` (tokens) fica fora do git pelo `.gitignore`.

## Comandos

Use o Gradle wrapper (no PowerShell do Windows: `.\gradlew.bat`). O Gradle precisa de um JDK 21+; nesta máquina o `JAVA_HOME` padrão aponta para o JDK 17, então defina antes: `$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"`.

- Build dos dois loaders: `./gradlew build` (os jars remapeados ficam em `fabric/build/libs` e `neoforge/build/libs`)
- Build de um loader: `./gradlew :fabric:build` / `./gradlew :neoforge:build`
- Rodar um cliente de desenvolvimento: `./gradlew :fabric:runClient` / `./gradlew :neoforge:runClient` (os diretórios de execução são `fabric/run` e `neoforge/run`)
- Todos os testes: `./gradlew :common:test` (JUnit 5; os testes existem apenas em `common`)
- Uma classe de teste: `./gradlew :common:test --tests net.thonyy.quickmine.QuickMineScannerTest`
- Um método de teste: `./gradlew :common:test --tests "net.thonyy.quickmine.QuickMineScannerTest.nomeDoMetodo"`
- Publicar no CurseForge e no Modrinth: `./gradlew publishMods` (Mod Publish Plugin, configurado no `build.gradle` da raiz). Usa `curseforge_id`, `modrinth_id` e `release_type` do `gradle.properties`, as notas do `CHANGELOG.md` e os tokens `CURSEFORGE_TOKEN`/`MODRINTH_TOKEN` (variáveis de ambiente ou o arquivo `.env` da raiz, que não deve ser compartilhado); o Modrinth só entra com `modrinth_id` e `MODRINTH_TOKEN` preenchidos, e sem `CURSEFORGE_TOKEN` tudo vira dry run em `build/publishMods`. Roda `:common:test` antes.

Não há ferramentas de lint/formatação configuradas.

## Arquitetura

**Layout dos módulos (Architectury).** `common` contém praticamente toda a lógica e é compilado com os mappings da Mojang. `fabric` e `neoforge` são camadas finas de plataforma (entrypoints, registro de key mappings, hooks de renderização, factory da tela de config, `fabric.mod.json` / `neoforge.mods.toml`) que embutem o `common` via Shadow + `remapJar`. As abstrações entre loaders vêm da Architectury API (`BlockEvent`, `PlayerEvent`, `ClientTickEvent`, `NetworkManager`), então código de gameplay novo deve ir em `common`; mexa nos módulos de loader apenas para o que a Architectury não cobre (por exemplo, o `RenderHighlightEvent.Block` do NeoForge é ligado ao `QuickMineOutlineRenderer` em `QuickMineNeoForgeClient`, com o equivalente do Fabric em `QuickMineFabricClient`). Mantenha classes exclusivas do cliente (Screens, renderers) fora dos entrypoints comuns/de servidor para que servidores dedicados não as carreguem. O `quickmine.mixins.json` existe, mas não há mixins registrados.

**Fluxo de mineração com o servidor como autoridade.**
1. O cliente (handler de tick em `client/KeyBindings` + `ActivationState`) acompanha a tecla (segurar/alternar) e envia `QuickMineStatePayload(active)` C2S via `QuickMineNetworking`. Só envia se `NetworkManager.canServerReceive(...)`, então o mod se comporta como vanilla em servidores sem ele.
2. O servidor guarda o estado ativo por jogador em `QuickMineState` (limpo ao entrar/sair/respawnar/parar o servidor; ligado em `QuickMine.init()`).
3. `QuickMineHandler` escuta o `BlockEvent.BREAK` da Architectury. Quando o jogador está ativo, o bloco passa pela whitelist do servidor (`QuickMineConfig.isBlockAllowed`, IDs ou `#tags` via `BlockFilter`) e, se `requireCorrectTool` estiver ligado, a ferramenta é a certa (`ToolProtection.isCorrectTool`), ele primeiro escaneia a veia inteira com `QuickMineScanner.findConnectedBlocks` (BFS; `VeinMatcher` decide quais blocos casam, incluindo variantes por tags como `minecraft:iron_ores`/`c:ores/iron`; `canAttemptBreak` barra blocos protegidos, inclusive spawn protection/world border via `level.mayInteract`, que o `destroyBlock` não checa; cada bloco da veia também precisa passar na whitelist) e depois chama `player.gameMode.destroyBlock(pos)` para cada bloco, de modo que drops/durabilidade/eventos vanilla continuam valendo. Um `DropCollector` faz uma consulta de entidades antes e outra depois do lote e move os novos `ItemEntity` (para o inventário ou para o bloco inicial, conforme `dropsToInventory`) e `ExperienceOrb` (para o jogador, se `collectXp`). Com `fellTrees`, depois dos troncos remove as folhas naturais (`findTreeLeaves`, que só anda para fora pela propriedade `DISTANCE`) pelo mesmo `player.gameMode.destroyBlock` (assim mods de claim também barram as folhas). Adiciona exaustão (`exhaustionPerBlock`) e envia `QuickMineResultPayload` para o HUD. Retorna `interruptFalse()` para cancelar a quebra original, já que o loop quebra o primeiro bloco (ou `pass()` se o scan não achou nada).
4. `PROCESSING_PLAYERS` é uma guarda contra recursão: as chamadas de `destroyBlock` do próprio handler disparam `BlockEvent.BREAK` de novo, e essas precisam passar direto. Libere-a no `finally`.
5. `ToolProtection` + a config `protectTool` interrompem a veia antes que a ferramenta quebre; o loop também para se a ferramenta quebrar no meio da veia.

**Preview/contorno no cliente.** `QuickMineOutlineRenderer` desenha o contorno previsto da veia usando o mesmo `QuickMineScanner.findConnectedBlocks` (com predicado/regras de parada somente leitura), assim o preview e a mineração real compartilham uma única travessia. O servidor envia suas regras ao cliente (`QuickMinePreviewRules` S2C no canal `preview_rules_v2`, enviado quando o jogador ativa ou após `/quickmine reload`; ignorado se a whitelist exceder `MAX_BLOCK_IDS`), e `PreviewToolBudget` espelha no cliente a proteção de ferramenta. O preview é apenas indicativo; o servidor decide o que de fato quebra.

**Config.** Dois arquivos JSON separados na pasta de config do loader: `quickmine.json` (regras do servidor: `maxBlocks` limitado a 1–256, `toggleMode`, `protectTool`, `allowedBlocks` onde vazio = todos e `#tag` é aceito, `requireCorrectTool`, `matchVariants`, `fellTrees`, `collectXp`, `dropsToInventory`, `exhaustionPerBlock` limitado a 0–1) via `QuickMineConfig`; campos ausentes no JSON mantêm os padrões de `QuickMineConfig.Settings`, e `quickmine-client.json` (configurações visuais) via `QuickMineClientConfig`. O carregamento mantém a última config válida se o parse falhar; os saves usam escrita com move atômico e publicam um snapshot imutável por um campo `volatile`. As telas usam `QuickMineConfig.snapshot()` como rascunho e só gravam no Salvar (`QuickMineAdvancedConfigScreen` edita o mesmo rascunho da tela principal). `/quickmine status` mostra as regras e `/quickmine reload` (nível 2) recarrega o arquivo e reenvia as regras de preview (`QuickMineCommands`). As telas de configuração no jogo (`QuickMineConfigScreen`, `QuickMineAdvancedConfigScreen`, `QuickMineVisualConfigScreen`) são expostas pelo Mod Menu no Fabric e por `IConfigScreenFactory` no NeoForge.

**Recursos.** As traduções ficam em `common/src/main/resources/assets/quickmine/lang/` (`en_us`, `pt_br`, `es_es`, `fr_fr`, `de_de`, `ru_ru`, `zh_cn`, `ja_jp`, `ko_kr`); toda chave nova precisa entrar em todos, e o `LangFilesTest` falha se algum arquivo tiver chaves ou `%s` diferentes do `en_us`. Alguns comentários do código existente estão em português.

## Observações

- Os diretórios `.gradle/*-baseline/` são snapshots da estrutura de build de experimentos anteriores (por exemplo, port para 1.21.6/1.21.7), não são código-fonte — ignore-os ao buscar. `fabric/run` e `neoforge/run` são diretórios de execução do ambiente de desenvolvimento (mundos, logs, crash reports), também não são código-fonte.
