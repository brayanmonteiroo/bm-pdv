# BM PDV

Sistema de **PDV** desktop em **JavaFX** + **SQLite** (BM = Brian Monteiro).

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

## Empacote futuro

É possível gerar instalador/app com `jpackage` a partir de um JAR shaded; fica como próximo passo de distribuição.

## Estrutura

```
src/main/java/br/com/mercadinho/
  App.java / Main.java
  model/ dao/ service/ controller/ util/
src/main/resources/
  fxml/  css/  schema.sql
```
