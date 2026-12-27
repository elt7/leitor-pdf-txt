# Leitor PDF & TXT

Visualizador nativo, ultraleve e **100% offline** para arquivos **PDF** e **TXT** no Android.

Versão: **1.0.0** (`versionCode` 1)

## Como o aplicativo funciona

O **Leitor PDF & TXT** não é um app de “abrir e procurar arquivos”. Ele entra na lista **Abrir com** do Android sempre que você toca em um `.pdf` ou `.txt` (também `.log` e `.md`) no gerenciador de arquivos, WhatsApp, Telegram, Downloads ou no navegador.

1. Abra o arquivo no app de origem.
2. Escolha **Leitor PDF & TXT** na folha **Abrir com**.
3. O documento abre na hora, sem conta, sem anúncio e sem rede.

Vários documentos podem ficar abertos ao mesmo tempo nos Recentes, cada um na sua própria tarefa.

### PDF

- Renderização nativa com `android.graphics.pdf.PdfRenderer` (sem PDFium, MuPDF ou pdf.js).
- Rolagem contínua, pinça para zoom, toque duplo para ampliar e indicador `1 / N` (toque para ir a uma página).
- **Modo noturno / Inverter cores** para leitura no escuro.
- **Imprimir** e **Compartilhar**.
- PDFs com senha não são suportados pelo renderizador nativo do Android; o app mostra um aviso claro em português.

### TXT

- Detecção de charset: UTF-8 (com ou sem BOM) e fallback para Windows-1252 / ISO-8859-1, para acentos do português (`ç`, `ã`, `é`, `ó`) em arquivos antigos.
- Busca no texto, tamanho da fonte, quebra de linha, tema claro/escuro, copiar tudo e compartilhar.
- Texto selecionável.

## Por que não há ícone na gaveta

Assim como o antigo Google PDF Viewer, este aplicativo **não declara** `MAIN` + `LAUNCHER`. Ele não ocupa a tela inicial nem a gaveta de apps. O ícone só aparece no sistema (Abrir com, Recentes, informações do app).

Para abrir um arquivo de novo, use o gerenciador de arquivos ou o app que recebeu o documento.

## Privacidade: zero permissões, 100% offline

O `AndroidManifest.xml` **não pede nenhuma permissão**:

- sem `INTERNET` e sem `ACCESS_NETWORK_STATE`
- sem `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` ou `MANAGE_EXTERNAL_STORAGE`

O arquivo é lido somente pelo URI que o Android entrega (`content://` ou `file://`), com `ContentResolver.openFileDescriptor` / `openInputStream` e a concessão temporária `FLAG_GRANT_READ_URI_PERMISSION`. Nada é enviado para a internet. Backup automático está desligado (`allowBackup="false"`).

## Requisitos

- Android 8.0 (API 26) ou superior
- JDK 17 para compilar

## Compilar

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

Os APKs saem em:

- `app/build/outputs/apk/debug/`
- `app/build/outputs/apk/release/`

O build `release` usa R8 (`minifyEnabled` + `shrinkResources`) para manter o APK pequeno.

## Assinatura opcional (GitHub Actions)

O workflow `.github/workflows/build-release.yml` roda em pull request, push em `main` e `workflow_dispatch`. Ele testa, gera APKs e, no push em `main`, publica a release `v1.0.0` com `leitor-pdf-txt-v1.0.0.apk`.

Se estes secrets existirem no repositório, o CI assina o release com o seu keystore:

| Secret | Conteúdo |
| --- | --- |
| `LEITOR_KEYSTORE_BASE64` | Keystore PKCS12 em Base64 |
| `LEITOR_KEYSTORE_PASSWORD` | Senha do keystore |
| `LEITOR_KEY_ALIAS` | Alias da chave |
| `LEITOR_KEY_PASSWORD` | Senha da chave |

Gerar o Base64 (não cole a senha no log):

```bash
base64 -w 0 release.p12
```

Se os secrets **não** estiverem definidos, o CI cria um keystore PKCS12 efêmero só para aquele job. O APK continua instalável, mas a assinatura muda a cada execução. Para atualizar o app por cima de uma instalação anterior, use sempre o mesmo keystore de produção.

As senhas nunca são impressas nos logs.

## Licença

Uso pessoal / código do repositório `elt7/leitor-pdf-txt`.
