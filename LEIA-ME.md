# TicoEmotes (Minecraft 1.20.1 Fabric)

**Estado:** código completo, ainda NÃO compilado nem testado no jogo.

## Gerar o JAR

### Opção A: pelo GitHub (sem instalar nada)
1. Crie um repositório e envie TODO o conteúdo desta pasta (inclusive `.github`).
2. Aba **Actions** > workflow **build** (se não iniciar sozinho, "Run workflow").
3. Baixe o artefato **TicoEmotes-jar** e extraia. Use o `ticoemotes-1.0.0.jar`.

### Opção B: IntelliJ IDEA
1. File > Open > selecione esta pasta.
2. Settings > Build Tools > Gradle: Gradle JVM = JDK 17; distribuição = "Wrapper".
3. Espere sincronizar (baixa o Minecraft, demora na primeira vez).
4. Painel Gradle > Tasks > build > build. O JAR sai em `build/libs/` (não use o `-sources`).
Para testar direto: Tasks > fabric > runClient.

## Instalar
Coloque o JAR e a Fabric API (versão para 1.20.1) na pasta `mods`, com Fabric Loader instalado.
Em servidor dedicado, faça o mesmo no servidor. Para LAN, todos instalam.

## Uso
Tecla **B** (mude em Opções > Controles). Andar, pular, agachar, levar dano ou "Parar" encerra a dança.
Os emotes repetem em ciclos de 4 s. Quem chega no meio vê a dança e ouve o som a partir do próximo ciclo.

## Trocar os áudios
Substitua os `.ogg` em `src/main/resources/assets/ticoemotes/sounds/`
(OGG Vorbis, **mono**, 4 segundos) e compile de novo. Um resource pack também serve.
Volume e câmera: `config/ticoemotes.json`.

## Se a compilação falhar
Copie o primeiro erro (linha com `error:` ou `What went wrong`) e peça a correção.
