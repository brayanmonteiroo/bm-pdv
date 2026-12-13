# BM PDV

Sistema de **PDV** desktop em **JavaFX** + **SQLite** (BM = Brayan Monteiro).

## Requisitos

- JDK 21+ (com `javac`)
- Maven 3.9+

```bash
export JAVA_HOME="$HOME/.local/opt/temurin-25"
export PATH="$JAVA_HOME/bin:$HOME/.local/bin:$PATH"
```

## Como rodar

```bash
mvn javafx:run
```

Usuário inicial:

| Usuário | Senha    | Perfil         |
|---------|----------|----------------|
| admin   | admin123 | Administrador  |

Banco: `data/loja.db` (cria sozinho; migra `mercadinho.db` se existir).

## Ícones / logo

- SVG: `src/main/resources/icons/bm-pdv-logo.svg` e `bm-pdv-mark.svg`
- PNG (janela/login): `bm-pdv-16.png` … `bm-pdv-256.png`
- A janela usa esses PNGs via `AppIcons`; a tela de login mostra o logo.

## Funcionalidades

- Login com mostrar/ocultar senha
- Perfis: Administrador e Operador
- Produtos com categoria, unidade, estoque mínimo e alerta na home
- Clientes (opcional na venda)
- PDV: busca por nome/SKU, atalhos F2/F12, pagamento (Dinheiro/PIX/Cartão) e troco
- Caixa: filtro por período, totais, por operador, top produtos, cancelamento com devolução de estoque, export CSV
- Valores em Real (R$)

## Testes

```bash
mvn test
```

## Empacotar com `jpackage` (por sistema operacional)

O código roda em Windows, macOS e Linux. O **instalador** precisa ser gerado **no SO de destino** (nativos do JavaFX/JRE).

### Ideia geral

1. Gerar um JAR com dependências (ou runtime com `jlink`)
2. Rodar `jpackage` com ícone e nome do app
3. Resultado típico:
   - Linux → `.deb` / imagem com launcher
   - Windows → `.exe` / `.msi` (build no Windows)
   - macOS → `.dmg` / `.app` (build no macOS)

### Exemplo (Linux, esboço)

```bash
# 1) Compilar
mvn -DskipTests package

# 2) (opcional) montar um runtime mínimo com jlink — ou usar o JDK completo
# 3) Empacotar (ajuste caminhos do JAR/classpath JavaFX conforme seu setup)
jpackage \
  --name "BM PDV" \
  --app-version 1.0.0 \
  --input target \
  --main-jar bm-pdv-1.0.0-SNAPSHOT.jar \
  --main-class br.com.mercadinho.Main \
  --icon src/main/resources/icons/bm-pdv-256.png \
  --dest dist \
  --type deb \
  --java-options "--enable-native-access=ALL-UNNAMED"
```

Observações:

- Com JavaFX modular, muitas vezes é preciso `--module-path` / runtime gerado com os módulos `javafx.controls` e `javafx.fxml`.
- O ícone no Linux costuma ser PNG; no Windows, `.ico`; no macOS, `.icns` (converta a partir do SVG/PNG).
- O banco SQLite continua sendo criado em `data/loja.db` relativo ao diretório de execução.

## Estrutura

```
src/main/java/br/com/mercadinho/
  App.java / Main.java
  model/ dao/ service/ controller/ util/
src/main/resources/
  fxml/  css/  icons/  schema.sql
```
