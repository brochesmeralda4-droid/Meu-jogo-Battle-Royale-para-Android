# NEXUS BATTLE — Android Starter 1.0.0

Projeto Android nativo em Kotlin com renderização OpenGL ES 2.0. Este pacote consolida o protótipo offline em uma versão-base 1.0.0.

## Incluído
- Aplicativo Android nativo com controles por toque.
- Cenário 3D low-poly, mapa dividido em setores, estradas, ponte, árvores e construções.
- Personagem NOVA, VOLT ou EMBER, com acessórios geométricos.
- Movimento, câmera por arrasto, pulo, tiro, recarga e cinco perfis de armas.
- Bots locais com perseguição, combate e eliminação.
- Itens coletáveis: munição, kits médicos, cura e colete.
- Zona segura que diminui e causa dano fora dela.
- Sequência visual de avião/paraquedas e aterrissagem automática.
- Casa explorável com porta interativa.
- HUD, minimapa esquemático com posição do jogador, mochila, configurações e seleção de personagem.
- Qualidade gráfica LEVE/MÉDIA/ALTA altera a quantidade de elementos desenhados.
- Perfil local persistente: eliminações, vitórias, partidas, derrotas, personagem e qualidade gráfica.

## Como abrir
1. Extraia o ZIP.
2. Abra a pasta `NEXUS_BATTLE` no Android Studio ou em outro ambiente compatível com projetos Gradle Android.
3. Aguarde a sincronização Gradle.
4. Compile o módulo `app` para gerar o APK.
5. Instale o APK em um dispositivo Android compatível.

Configuração: compileSdk 35, targetSdk 35, minSdk 23, Android Gradle Plugin 8.7.3 e Kotlin 2.0.21.

## Limitações importantes
- Esta é uma base jogável offline/protótipo, não um battle royale comercial completo.
- DUO BOT e SQUAD BOT são rótulos de modos locais; não existem equipes reais nem outros jogadores conectados.
- Multiplayer online, matchmaking, contas, servidores autoritativos, chat e anti-cheat ainda não estão implementados. Eles exigem backend, infraestrutura de rede, autenticação e testes separados; não são simulados como se estivessem prontos.
- O visual usa geometria low-poly gerada por código; não inclui modelos profissionais, animações esqueléticas, áudio ou mapas de alta fidelidade.
- O minimapa é esquemático.
- O salvamento local acontece no ciclo de pausa/fechamento do app usando SharedPreferences.
- O código ainda precisa ser sincronizado, compilado e testado no Android Studio e em aparelhos reais. Nenhum APK compilado é incluído neste ZIP.

## Próximas etapas técnicas reais
1. Compilar e corrigir eventuais erros de integração no ambiente Android.
2. Testar desempenho, toque multitouch, colisões e ciclo de vida em aparelhos físicos.
3. Implementar backend multiplayer com servidor autoritativo e sincronização de estado.
4. Adicionar recursos artísticos, áudio, animações e testes de segurança.


## Multiplayer foundation added in 1.1.0
- Added `server/src/NexusServer.kt`: a Kotlin/JVM TCP lobby and position-snapshot relay.
- Added Android `OnlineClient.kt` and Android INTERNET permission.
- The client/server protocol can connect and exchange player-position messages after a server is hosted.
- IMPORTANT: network transport is a foundation only. It is not yet connected to the in-game renderer, remote avatars, combat replication, matchmaking, accounts, or production security. The server must be hosted and configured by the developer; no public server is included.


## Build APK from an Android phone using GitHub Actions
This project includes `.github/workflows/android-apk.yml`.
1. Upload/push the full project folder contents to a GitHub repository's `main` branch.
2. Open the repository on GitHub in a browser.
3. Open the **Actions** tab and select **Build NEXUS BATTLE APK**.
4. Tap **Run workflow** and confirm.
5. Wait for the workflow to finish successfully.
6. Open the completed run and download the `NEXUS-BATTLE-debug-APK` artifact.
7. Extract the downloaded artifact ZIP to get `app-debug.apk`.

The workflow builds a debug APK in GitHub-hosted CI. It does not provide a signed production release. A failed build must be diagnosed from the workflow logs.
