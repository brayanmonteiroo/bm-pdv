package br.com.mercadinho.util;

import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.util.List;
import java.util.Objects;

public final class AppIcons {

    private static final List<String> ICON_PATHS = List.of(
            "/icons/bm-pdv-16.png",
            "/icons/bm-pdv-32.png",
            "/icons/bm-pdv-64.png",
            "/icons/bm-pdv-128.png",
            "/icons/bm-pdv-256.png"
    );

    private AppIcons() {
    }

    public static void applyTo(Stage stage) {
        for (String path : ICON_PATHS) {
            var url = AppIcons.class.getResource(path);
            if (url != null) {
                stage.getIcons().add(new Image(url.toExternalForm()));
            }
        }
    }

    public static Image logo() {
        return new Image(Objects.requireNonNull(
                AppIcons.class.getResource("/icons/bm-pdv-256.png"),
                "Ícone BM PDV não encontrado"
        ).toExternalForm());
    }
}
