# GarantiaVault

Cofre digital de **garantias, notas fiscais e manutenções preventivas** em **Android Nativo** (Kotlin + Jetpack Compose + Material 3).

O aplicativo resolve três problemas cotidianos relacionados ao patrimônio pessoal: extravio de notas fiscais, descoberta tardia de garantias expiradas e esquecimento de manutenções recorrentes (troca de óleo, troca de refil de purificador, higienização de ar-condicionado).

---

## Principais Funcionalidades (MVP Fase 1)

- **Dashboard Patrimonial**
  - Grade 2×2 de KPIs: *Patrimônio Protegido* (R$), *Garantias Ativas*, *Vencendo em 30 dias* (destaque âmbar) e *Manutenções Pendentes/Atrasadas* (destaque vermelho).
  - Seção **Atenção Imediata** priorizando manutenções atrasadas/próximas e garantias prestes a expirar, com conclusão rápida.
  - Gráfico nativo em **Jetpack Compose Canvas** exibindo a distribuição do valor patrimonial por categoria.
  - Atalho principal **"+ Adicionar Bem via Nota Fiscal"**.
- **Meus Bens**
  - Busca instantânea por nome, marca, modelo, número de série ou loja.
  - Filtros combináveis por **Categoria**, **Status da Garantia** (`Ativa`, `Vencendo`, `Expirada`, `Sem garantia`) e **Ordenação** (*Vencimento mais próximo*, *Maior valor*, *Mais recente*, *A–Z*).
  - Barra visual de progresso da garantia com gradação cromática e contagem regressiva legível.
- **Cadastro / Scanner de Nota Fiscal (OCR Simulado)**
  - Seleção de imagem (Android Photo Picker) ou PDF/imagem (`OpenDocument`) + 3 presets em 1 toque (**Notebook**, **Geladeira**, **Smart TV**).
  - Animação de extração (1,5s), preenchimento automático com selo de confiança (ex.: `97% confiança`) e anexo do comprovante.
  - Formulário revisável com validações inline, entrada monetária em BRL armazenada em centavos (`Long`), `DatePicker` Material 3, garantia estendida e cadastro de planos de manutenção recorrente.
- **Detalhe do Bem**
  - Resumo completo do bem, status e progresso da garantia, breakdown de cobertura (fabricante + estendida) e metadados fiscais.
  - **Visualizador de Anexos em Tela Cheia** com zoom por pinça e pan para imagens e primeira página de PDFs (`PdfRenderer`), além de adicionar/remover anexos.
  - **Planos e Histórico de Manutenções**: planos ativos com recálculo automático da próxima data prevista + timeline cronológica com total investido.
  - **Acionar Garantia**: BottomSheet com checklist interativo e texto pronto para SAC (produto, marca/modelo, nº de série, compra, loja, chave NF-e e status da garantia) com botões **Copiar texto** e **Compartilhar**.
  - **Exportar Dossiê (PDF)**: geração nativa em A4 via `android.graphics.pdf.PdfDocument` compartilhada pelo Android ShareSheet via `FileProvider`.
- **Manutenções**
  - Agrupamento por **Atrasadas**, **Próximos 30 dias**, **Futuras** e **Histórico Concluído**, com ação rápida **Concluir** em um toque.
- **Modo Demo (TopAppBar)**
  - Ícone discreto na barra superior abrindo `ModalBottomSheet` com:
    - **Resetar Dados de Exemplo** (restaura os 8 bens iniciais com datas relativas a `LocalDate.now()`).
    - **Simular Erro de Rede** (força falha na próxima operação para validar `Snackbar` + botão *Tentar novamente*).
    - **Latência Simulada** (*Instantânea 0ms*, *Normal 300ms*, *Lenta 1500ms*) para visualizar os *skeleton loaders* em shimmer.

---

## Arquitetura

O projeto adota **Arquitetura Limpa em Camadas** com **MVVM + Unidirectional Data Flow (`StateFlow`)** e inversão de dependência orientada à migração da Fase 2:

```text
app/src/main/java/com/garantiavault/app/
├── domain/                         # Kotlin puro (sem dependência de Android UI)
│   ├── model/AssetModels.kt        # Entidades, enums, filtros e contratos de dados
│   ├── repository/AssetRepository.kt
│   ├── service/OcrInvoiceService.kt
│   └── rules/
│       ├── WarrantyCalculator.kt   # RF01: status, prazo total, % consumido e rótulos PT-BR
│       ├── MaintenanceRules.kt     # RF03: recorrência, urgência e fila de Atenção Imediata
│       ├── CurrencyFormatter.kt    # Formatação/parsing BRL em centavos (Long)
│       └── WarrantyClaimBuilder.kt # Checklist e texto pronto para SAC
├── data/                           # Infraestrutura desacoplada (Fase 1 local / mock-first)
│   ├── local/
│   │   ├── AssetJsonSerializer.kt  # Persistência JSON versionada (garantiavault_v1.json)
│   │   └── AttachmentStorageManager.kt # RF04: cópia para filesDir/attachments e DANFE demo
│   ├── network/MockNetworkSimulator.kt # Latência configurável e injeção de falha one-shot
│   ├── seed/SeedDataProvider.kt    # 8 bens realistas com datas dinâmicas
│   ├── repository/MockAssetRepository.kt
│   ├── service/MockOcrInvoiceService.kt # RF02: OCR simulado (presets + palavras-chave)
│   └── pdf/AssetDossierPdfGenerator.kt  # Dossiê nativo via PdfDocument + FileProvider
├── di/AppContainer.kt              # Injeção de dependência manual (ponto único de troca)
└── ui/                             # Jetpack Compose + Material 3 (Claro/Escuro, Edge-to-Edge)
    ├── theme/
    ├── components/                 # Shimmers, gráfico Canvas, barras de garantia, Modo Demo
    ├── dashboard/
    ├── assets/
    ├── form/
    ├── detail/
    ├── maintenance/
    └── navigation/
```

### Decisões Técnicas

- **Valores monetários em centavos (`Long`)**: todos os preços e custos (`purchasePriceCents`, `costCents`, `estimatedCostCents`) são inteiros em centavos para evitar arredondamentos de `Double`/`Float`.
- **Datas com `java.time.LocalDate` e `Instant`**: `minSdk = 26` oferece suporte nativo à API `java.time` sem overhead adicional.
- **Persistência versionada com escrita atômica**: os dados locais da Fase 1 são salvos em `filesDir/garantiavault_v1.json` via arquivo temporário + rename.
- **Isolamento de UI**: nenhum Composable ou ViewModel acessa arquivos JSON, `ContentResolver` de persistência ou dados mockados diretamente — todo fluxo passa por `AssetRepository` e `OcrInvoiceService`.

---

## Como Compilar, Rodar e Testar

### Pré-requisitos
- Android Studio Ladybug ou superior (JDK 17+)
- Android SDK com plataforma **API 36** instalada

### Compilar o APK de Debug
```bash
./gradlew assembleDebug
```

### Executar Testes Unitários
```bash
./gradlew testDebugUnitTest
```

Os testes cobrem:
- `WarrantyCalculatorTest`: cálculo de status (`ACTIVE`, `EXPIRING_SOON`, `EXPIRED`, `NONE`), garantia estendida e limitação de progresso (`0f..1f`).
- `MaintenanceRulesTest`: recálculo automático de `lastPerformedAt` e `nextDueDate` (RF03), manutenção avulsa e priorização da fila de atenção imediata.
- `CurrencyFormatterTest`: formatação e parsing BRL exatos em centavos (`Long`).
- `MockAssetRepositoryTest`: seed inicial de 8 bens com datas dinâmicas, filtros, ordenação, persistência em JSON, `logMaintenance`, `resetDemoData` e simulação de erro de rede.
- `MockOcrInvoiceServiceTest`: extração via presets e reconhecimento por palavras-chave no nome do arquivo.

### Executar no Emulador / Dispositivo
1. Abra o diretório do projeto no Android Studio.
2. Aguarde a sincronização do Gradle.
3. Selecione um emulador (API 26+) e execute a configuração **app**.

---

## Guia de Migração para a Fase 2 (Backend, Banco Real e OCR)

Nenhuma tela Compose, ViewModel ou regra de domínio (`domain/rules/*`) precisa ser reescrita para evoluir para produção. Todas as substituições ficam concentradas em `di/AppContainer.kt` e na camada `data/`:

| Capacidade | Implementação Fase 1 | Substituição na Fase 2 | Contrato preservado |
| :--- | :--- | :--- | :--- |
| **Persistência e API de Bens** | `data/repository/MockAssetRepository.kt` + `JsonFileAssetStore` | `RemoteFirstAssetRepository` combinando **Room** (cache offline) + **Retrofit/Ktor** | `domain/repository/AssetRepository.kt` |
| **OCR de Notas Fiscais** | `data/service/MockOcrInvoiceService.kt` | `RemoteOcrInvoiceService` (Document AI, ML Kit ou API própria de parsing de NF-e/QR Code SEFAZ) | `domain/service/OcrInvoiceService.kt` |
| **Armazenamento de Anexos** | `data/local/AndroidAttachmentStorageManager.kt` (`filesDir/attachments`) | `CloudAttachmentStorageManager` com upload para Cloud Storage/S3 e retorno de *Signed URLs* em `Attachment.localUri` | `data/local/AttachmentStorage` |
| **Simulador de Rede** | `data/network/MockNetworkSimulator.kt` | Remover do `AppContainer` em builds de produção (manter apenas no *flavor* `demo`) | — |

### Passos objetivos na Fase 2
1. Criar o banco Room (`AssetEntity`, `MaintenancePlanEntity`, `MaintenanceLogEntity`, `AttachmentEntity`) e o cliente HTTP (`AssetApiService`).
2. Implementar `AssetRepository` sincronizando Room + API remota.
3. Implementar `OcrInvoiceService` enviando a imagem/PDF ou chave de acesso NF-e para o serviço de extração real.
4. Atualizar a instanciação de `assetRepository`, `ocrInvoiceService` e `attachmentStorage` dentro de `di/AppContainer.kt`.
