# Leitor PDF & TXT

Visualizador nativo, ultraleve e **100% offline** para arquivos **PDF**, **TXT**, **XML**, **HTML**, **JSON** e outros arquivos de texto, código e configuração no Android.

Versão: **1.1.2** (`versionCode` 4)

## Como o aplicativo funciona

O **Leitor PDF & TXT** não é um app de “abrir e procurar arquivos”. Ele entra na lista **Abrir com** do Android sempre que você toca em um documento suportado no gerenciador de arquivos, WhatsApp, Telegram, Downloads ou no navegador.

Formatos abertos pelo visualizador rápido de texto:

- texto: `.txt`, `.log`, `.md`, `.csv`
- markup e dados: `.xml`, `.html`, `.htm`, `.json`
- código: `.java`, `.kt`, `.kts`, `.gradle`, `.py`, `.js`, `.ts`, `.css`, `.sql`, `.c`, `.cpp`, `.h`, `.sh`
- configuração: `.properties`, `.yaml`, `.yml`, `.toml`, `.ini`, `.cfg`, `.conf`
- PDF: `.pdf`

1. Abra o arquivo no app de origem.
2. Escolha **Leitor PDF & TXT** na folha **Abrir com**.
3. O documento abre na hora, sem conta, sem anúncio e sem rede.

Vários documentos podem ficar abertos ao mesmo tempo nos Recentes, cada um na sua própria tarefa.

### PDF

- Renderização nativa com `android.graphics.pdf.PdfRenderer` (sem PDFium, MuPDF ou pdf.js).
- PDFs com acesso aleatório abrem diretamente. Para fontes sequenciais, o leitor copia até 256 MiB em cache privado, reservando 64 MiB livres. A cópia fica sem nome durante a leitura e é liberada ao fechar o último descritor.
- Rolagem contínua, pinça para zoom, toque duplo para ampliar e indicador `1 / N` (toque para ir a uma página).
- **Modo noturno / Inverter cores** para leitura no escuro.
- **Imprimir** e **Compartilhar**.
- PDFs com senha não são suportados pelo renderizador nativo do Android; o app mostra um aviso claro em português.

### TXT, XML, HTML, JSON e código

- Detecção de charset: UTF-8 (com ou sem BOM) e fallback para Windows-1252 / ISO-8859-1, para acentos do português (`ç`, `ã`, `é`, `ó`) em arquivos antigos.
- Busca no texto, tamanho da fonte, quebra de linha, tema claro/escuro, copiar tudo e compartilhar.
- Texto selecionável.
- Arquivos de código e markup (`.xml`, `.html`, `.json`, `.java`, `.kt` e semelhantes) abrem em fonte monoespaçada. O menu permite ligar ou desligar essa fonte.

O app aceita `text/*` e tipos como `application/xml`, `application/json` e `application/yaml`. Quando o gerenciador envia `application/octet-stream` (comum no Samsung My Files para `AndroidManifest.xml`, `.kt`, `.java`, `.json`, `.gradle` e outros), a extensão do arquivo ainda coloca o **Leitor PDF & TXT** em **Abrir com**.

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

## Publicação assinada (GitHub Actions)

O workflow `.github/workflows/build-release.yml` executa testes e gera APKs de teste em pull requests e pushes em `main`. Para publicar uma nova release, execute manualmente o workflow em `main` com `publish=true`. A publicação exige a chave de produção correspondente ao certificado verificado, confere pacote e versões e recusa tags ou releases existentes.

Os quatro secrets são obrigatórios para assinar e publicar uma release oficial:

| Secret | Conteúdo |
| --- | --- |
| `LEITOR_KEYSTORE_BASE64` | Keystore PKCS12 em Base64 |
| `LEITOR_KEYSTORE_PASSWORD` | Senha do keystore |
| `LEITOR_KEY_ALIAS` | Alias da chave |
| `LEITOR_KEY_PASSWORD` | Senha da chave |

Nos builds de teste, o CI cria um keystore PKCS12 efêmero sem acessar os secrets de produção. Não use APKs de teste para atualizar uma instalação anterior. A versão oficial deve utilizar o mesmo certificado do APK público de referência.

As senhas nunca são impressas nos logs.

## Changelog

### 1.1.2

- Publicação manual protegida, com validação de identidade e assinatura do APK.
- Preserva tags e releases existentes; nenhum novo recurso de interface.

### 1.1.1

- Valida acesso aleatório e limita o cache temporário de PDFs.

### 1.1.0

- Abre XML, HTML, JSON, Java, Kotlin e outros arquivos de texto, código e configuração via **Abrir com**.
- Reconhece `text/*`, `application/xml`, `application/json`, `application/yaml`, `application/toml` e o fallback `application/octet-stream` por extensão.
- Fonte monoespaçada padrão para código e markup, com opção no menu.
- Continua sem permissões, 100% offline, ultraleve e sem ícone na gaveta.

### 1.0.0

- Visualizador nativo de PDF e TXT.

## Licença

Uso pessoal / código do repositório `elt7/leitor-pdf-txt`.
