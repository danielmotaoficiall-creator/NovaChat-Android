# NovaChat 2.0 — Android Flagship (Jetpack Compose · Material 3)

Aplicativo Android nativo de mensageria desenvolvido em **Kotlin + Jetpack Compose + Material 3 Expressive**, projetado com **Tri-Theme calibrado para OLED (WCAG 2.2 AA)** e arquitetura **MVVM + UDF (`StateFlow`)**.

## Destaques Visuais & Arquitetura

- **Tri-Theme nativo (alternável ao vivo na aba Você):**
  - **Lights Out (Estilo X):** preto puro OLED (`#000000`) com contraste `19.87:1` e acento *Electric Indigo* (`#4F5BFF`).
  - **Ink Obsidian:** grafite profundo (`#090A0E`) com contraste `18.15:1`.
  - **Warm Ceramic:** modo claro editorial (`#F5F4F0`) com contraste `16.88:1`.
- **11 Telas Coesas + Overlays Nativos:**
  1. Boas-vindas / Auth (com Android 12+ Native SplashScreen API)
  2. Criar Conta & Verificação OTP (2 etapas, validação `@usuario` e auto-fill SMS)
  3. Conversas (Fixados horizontais, filtros, FAB sem colisão e *Floating Pill Bottom Bar*)
  4. Status & Momentos (cards editoriais + *Story Viewer* em tela cheia)
  5. Conversa Ativa (bolhas agrupadas com raios adaptativos, áudio tocável, reações, resposta e *morph* Microfone → Enviar)
  6. Detalhes do Grupo (4 ações rápidas, silenciar, link de convite copiável e papéis Admin/Membro)
  7. Busca Global (escopos Pessoas/Mensagens/Arquivos/Links com destaque de termo)
  8. Chamadas (filtro Todas/Perdidas, link HD e overlay de chamada ativa)
  9. Contatos (índice A–Z com botões diretos de Chat e Voz)
  10. Mídia Compartilhada (Fotos por período + Lightbox, Vídeos e Documentos)
  11. Você (Hub unificado de Perfil + QR de Contato + Configurações + Reduzir Movimento)

## Requisitos para abrir no Android Studio

- **Android Studio:** Ladybug / Meerkat ou superior
- **JDK:** 17 ou 21
- **Android SDK:** `compileSdk 35` / `minSdk 26`

## Comandos Gradle

```bash
# Rodar testes unitários
./gradlew testDebugUnitTest

# Compilar APK Debug
./gradlew assembleDebug

# Rodar Android Lint
./gradlew lintDebug
```

O APK compilado é gerado em `app/build/outputs/apk/debug/app-debug.apk`.
