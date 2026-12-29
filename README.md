# ListaScan

Aplicativo Android para criar e somar sua **lista de compras de supermercado** automaticamente apenas apontando a câmera para as etiquetas de preço nas prateleiras — com visual inspirado no **Apple Liquid Glass (iOS 26)** e leitura OCR **100% offline** via Google ML Kit.

## Principais Recursos

- **Scanner ao vivo sem precisar tirar foto:** usa CameraX + Google ML Kit Text Recognition (offline) com mira centralizada para ignorar etiquetas vizinhas.
- **Extração inteligente de etiquetas brasileiras:** captura automaticamente:
  - Nome completo do produto (sem abreviações com `...`)
  - Preço principal (ignora preços antigos *"De R$"*, lê centavos separados e ofertas)
  - Peso / medida / embalagem (`kg`, `g`, `L`, `ml`, packs, itens a granel)
  - Preço por quilo / litro / unidade (lido da etiqueta ou calculado automaticamente)
  - Detalhes extras (`Oferta`, `De R$ ...`, `Atacado R$ ...`, `Clube`, código de barras)
- **Adição automática com estabilidade multi-frame:** tolera pequenas oscilações da câmera, seleciona o frame mais completo, evita duplicação e oferece **Desfazer** e **Editar** instantâneos.
- **Retorno por voz em PT-BR:** lê em voz alta o produto e o valor adicionado (com botão rápido para silenciar).
- **Categorização automática e filtros:** organiza a lista em **Alimentação**, **Bebidas**, **Higiene Pessoal**, **Limpeza**, **Pet** e **Outros**, permitindo ver tudo agrupado ou filtrar apenas uma categoria com subtotal próprio.
- **Soma ao vivo e salvamento local:** exibe o total atualizado tanto na câmera quanto no carrinho e persiste os itens localmente no aparelho.
- **Design Apple Liquid Glass:** superfícies translúcidas com bordas especulares, fundo fluido luminoso (modo claro e escuro) e dock inferior flutuante.

## Download do APK

Baixe o APK assinado mais recente diretamente na aba **[Releases](../../releases)** (`ListaScan-v1.2.1.apk`, compatível com Android 7.0+).

## Tecnologias

- **Kotlin** + **Jetpack Compose** + **Material 3** (com camada visual customizada **Liquid Glass**)
- **CameraX** (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`)
- **Google ML Kit Text Recognition** (modelo latino embarcado offline)
- **Kotlinx Serialization** (persistência local em JSON)
- **Android TextToSpeech** (`pt-BR`)

## Como compilar localmente

```bash
# Executar testes unitários e simulações de captura de câmera
./gradlew testDebugUnitTest

# Compilar APK de debug
./gradlew assembleDebug

# Compilar APK de release
./gradlew assembleRelease
```

> **Assinatura de release:** se o arquivo `app/listascan-release.jks` não estiver presente localmente, o Gradle utiliza automaticamente a assinatura `debug` para facilitar compilações locais após clonar o repositório.
