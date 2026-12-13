#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

if [[ -z "${JAVA_HOME:-}" ]]; then
  if [[ -d "$HOME/.local/opt/temurin-25" ]]; then
    export JAVA_HOME="$HOME/.local/opt/temurin-25"
  elif [[ -d "$HOME/.local/opt/temurin-21" ]]; then
    export JAVA_HOME="$HOME/.local/opt/temurin-21"
  fi
fi

if [[ -z "${JAVA_HOME:-}" || ! -x "$JAVA_HOME/bin/jpackage" ]]; then
  echo "Defina JAVA_HOME apontando para um JDK com jpackage/jlink." >&2
  exit 1
fi

export PATH="$JAVA_HOME/bin:${PATH:-}"

APP_NAME="BM PDV"
APP_VERSION="$(mvn -q -DforceStdout help:evaluate -Dexpression=project.version)"
MAIN_JAR="bm-pdv-${APP_VERSION}.jar"
MAIN_CLASS="br.com.mercadinho.Main"
ICON="$ROOT/src/main/resources/icons/bm-pdv-256.png"
INPUT="$ROOT/target/jpackage-input"
RUNTIME="$ROOT/target/runtime"
DIST="$ROOT/dist"
JAVAFX_VERSION="$(mvn -q -DforceStdout help:evaluate -Dexpression=javafx.version)"
M2="${HOME}/.m2/repository/org/openjfx"

detect_type() {
  if command -v rpmbuild >/dev/null 2>&1; then
    echo "rpm"
    return
  fi
  if command -v dpkg-deb >/dev/null 2>&1; then
    echo "deb"
    return
  fi
  echo ""
}

PACKAGE_TYPE="${1:-$(detect_type)}"
if [[ -z "$PACKAGE_TYPE" ]]; then
  echo "Nenhuma ferramenta de pacote encontrada." >&2
  echo "Fedora: sudo dnf install -y rpm-build" >&2
  echo "Debian/Ubuntu: sudo apt install -y dpkg-dev" >&2
  exit 1
fi

if [[ "$PACKAGE_TYPE" != "rpm" && "$PACKAGE_TYPE" != "deb" ]]; then
  echo "Uso: $0 [rpm|deb]" >&2
  exit 1
fi

USE_DOCKER_RPM=0
if [[ "$PACKAGE_TYPE" == "rpm" ]] && ! command -v rpmbuild >/dev/null 2>&1; then
  if command -v docker >/dev/null 2>&1; then
    echo "rpmbuild local ausente — usando Docker (fedora) para gerar o RPM."
    USE_DOCKER_RPM=1
  else
    echo "rpmbuild não encontrado. Instale: sudo dnf install -y rpm-build" >&2
    echo "Ou instale Docker para gerar o RPM em container." >&2
    exit 1
  fi
fi

if [[ "$PACKAGE_TYPE" == "deb" ]] && ! command -v dpkg-deb >/dev/null 2>&1; then
  echo "dpkg-deb não encontrado. Instale: sudo apt install -y dpkg-dev" >&2
  exit 1
fi

echo "==> Compilando e montando classpath (sem JavaFX)..."
mvn -q -DskipTests package

if [[ ! -f "$INPUT/$MAIN_JAR" ]]; then
  echo "JAR não encontrado em $INPUT/$MAIN_JAR" >&2
  exit 1
fi

resolve_javafx_module_path() {
  local arch_classifier="linux"
  local uname_s
  uname_s="$(uname -s)"
  case "$uname_s" in
    Linux*) arch_classifier="linux" ;;
    Darwin*) arch_classifier="mac" ;;
    *) arch_classifier="linux" ;;
  esac

  local modules=(base graphics controls fxml)
  local paths=()
  local mod jar platform_jar
  for mod in "${modules[@]}"; do
    jar="$M2/javafx-${mod}/${JAVAFX_VERSION}/javafx-${mod}-${JAVAFX_VERSION}.jar"
    platform_jar="$M2/javafx-${mod}/${JAVAFX_VERSION}/javafx-${mod}-${JAVAFX_VERSION}-${arch_classifier}.jar"
    if [[ ! -f "$jar" ]]; then
      echo "JAR JavaFX ausente: $jar (rode mvn package antes)" >&2
      exit 1
    fi
    paths+=("$jar")
    if [[ -f "$platform_jar" ]]; then
      paths+=("$platform_jar")
    fi
  done
  local IFS=':'
  echo "${paths[*]}"
}

JAVAFX_MP="$(resolve_javafx_module_path)"

echo "==> Gerando runtime com jlink (JDK + JavaFX)..."
rm -rf "$RUNTIME"
jlink \
  --strip-debug \
  --no-header-files \
  --no-man-pages \
  --compress=zip-6 \
  --module-path "$JAVAFX_MP" \
  --add-modules "java.base,java.desktop,java.logging,java.naming,java.sql,java.xml,jdk.unsupported,jdk.localedata,jdk.crypto.ec,jdk.crypto.cryptoki,javafx.base,javafx.graphics,javafx.controls,javafx.fxml" \
  --output "$RUNTIME"

echo "==> Empacotando ($PACKAGE_TYPE)..."
mkdir -p "$DIST"
rm -f "$DIST"/*."$PACKAGE_TYPE" 2>/dev/null || true

run_jpackage() {
  jpackage \
    --type "$PACKAGE_TYPE" \
    --name "BM PDV" \
    --linux-package-name "bm-pdv" \
    --app-version "$APP_VERSION" \
    --description "Sistema de ponto de venda" \
    --vendor "Brayan Monteiro" \
    --copyright "Brayan Monteiro" \
    --runtime-image "$RUNTIME" \
    --input "$INPUT" \
    --main-jar "$MAIN_JAR" \
    --main-class "$MAIN_CLASS" \
    --icon "$ICON" \
    --dest "$DIST" \
    --java-options "--enable-native-access=ALL-UNNAMED" \
    --linux-menu-group "Office" \
    --linux-shortcut \
    --linux-app-category "Office"
}

if [[ "$USE_DOCKER_RPM" -eq 1 ]]; then
  docker run --rm \
    -v "$ROOT":/work \
    -v "$JAVA_HOME":/opt/java:ro \
    -e JAVA_HOME=/opt/java \
    -e PATH=/opt/java/bin:/usr/bin:/bin \
    -w /work \
    fedora:41 \
    bash -lc "
      set -e
      dnf install -y rpm-build >/dev/null
      jpackage \
        --type rpm \
        --name 'BM PDV' \
        --linux-package-name bm-pdv \
        --app-version '$APP_VERSION' \
        --description 'sistema de ponto de venda' \
        --vendor 'Brayan Monteiro' \
        --runtime-image /work/target/runtime \
        --input /work/target/jpackage-input \
        --main-jar '$MAIN_JAR' \
        --main-class '$MAIN_CLASS' \
        --icon /work/src/main/resources/icons/bm-pdv-256.png \
        --dest /work/dist \
        --java-options '--enable-native-access=ALL-UNNAMED' \
        --linux-menu-group Office \
        --linux-shortcut \
        --linux-app-category Office
    "
else
  run_jpackage
fi

echo
echo "Pacote gerado em:"
ls -la "$DIST"/*."$PACKAGE_TYPE"
echo
echo "Instalar (Fedora): sudo dnf install -y $DIST/bm-pdv-${APP_VERSION}-1.*.rpm"
echo "Instalar (Debian): sudo apt install -y ./$DIST/bm-pdv_*.deb"
