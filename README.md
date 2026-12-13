# BM PDV

Sistema de **PDV** desktop em **JavaFX** + **SQLite** (BM = Brayan Monteiro).

## Requisitos (desenvolvimento)

- JDK 21+ com `javac`, `jlink` e `jpackage`
- Maven 3.9+

```bash
export JAVA_HOME="$HOME/.local/opt/temurin-25"
export PATH="$JAVA_HOME/bin:$HOME/.local/bin:$PATH"
```

## Como rodar (dev)

```bash
mvn javafx:run
```

Usuário inicial:

| Usuário | Senha    | Perfil         |
|---------|----------|----------------|
| admin   | admin123 | Administrador  |

Banco: `~/.bm-pdv/loja.db` (cria sozinho; migra `./data/loja.db` ou `mercadinho.db` se existirem).

## Ícones / logo

- SVG: `src/main/resources/icons/bm-pdv-logo.svg`, `bm-pdv-mark.svg`
- PNG / ICO: `bm-pdv-*.png`, `bm-pdv.ico`

## Funcionalidades

- Login com mostrar/ocultar senha
- Perfis: Administrador e Operador
- Produtos, clientes, venda (PDV) e caixa
- Runtime embutido nos instaladores (usuário final **não** precisa de JDK)

## Testes

```bash
mvn test
```

## Empacotar instaladores (DEB / RPM / EXE)

Sem `app-image`. Só instaladores:

| Pacote | Onde gerar | Ferramentas extras |
|--------|------------|--------------------|
| `.rpm` | Fedora     | `rpm-build`        |
| `.deb` | Debian/Ubuntu | `dpkg-dev`      |
| `.exe` | Windows    | [WiX Toolset](https://wixtoolset.org/) |

Cada pacote embute JRE + JavaFX. Gere **no SO de destino**.

### Fedora → RPM

```bash
export JAVA_HOME="$HOME/.local/opt/temurin-25"
export PATH="$JAVA_HOME/bin:$PATH"

# Opção A: rpm-build no host
sudo dnf install -y rpm-build
./scripts/package-linux.sh rpm

# Opção B: sem rpm-build local — o script usa Docker (imagem fedora)
# (precisa ter docker instalado e rodando)
./scripts/package-linux.sh rpm
```

Instalar e abrir:

```bash
sudo dnf install -y ./dist/bm-pdv-*.rpm
bm-pdv
# ou pelo menu de aplicativos: bm-pdv
```

### Debian/Ubuntu → DEB

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk maven dpkg-dev
# (ou Temurin 21+/25 com jpackage no JAVA_HOME)
./scripts/package-linux.sh deb
sudo apt install -y ./dist/bm-pdv_*.deb
bm-pdv
```

### Windows → EXE

1. Instale JDK Temurin 21+ (com `jpackage`)
2. Instale Maven
3. Instale [WiX Toolset](https://wixtoolset.org/) e deixe no `PATH`
4. No Prompt/PowerShell, na pasta do projeto:

```bat
scripts\package-windows.bat
```

Instale o `.exe` gerado em `dist\` com dois cliques.

### O que o script faz

1. `mvn package` → JAR + deps (sem JavaFX) em `target/jpackage-input/`
2. `jlink` → runtime JDK+JavaFX em `target/runtime/`
3. `jpackage` → instalador em `dist/`

## Estrutura

```
src/main/java/br/com/mercadinho/
scripts/package-linux.sh
scripts/package-windows.bat
src/main/resources/fxml/ css/ icons/ schema.sql
```
