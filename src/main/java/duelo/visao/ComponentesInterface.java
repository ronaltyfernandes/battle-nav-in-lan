package duelo.visao;

import duelo.audio.GerenciadorAudio;
import duelo.audio.Som;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.URL;

public final class ComponentesInterface {

    private static final String FAMILIA_MONOSPACADA =
            Font.getFamilies().contains("Consolas") ? "Consolas" : "Monospaced";

    private static final Image IMAGEM_FUNDO_COMANDO = carregarImagem("/duelo/sprites/fundo_comando.png");
    private static final Image IMAGEM_FAIXA_ALERTA = carregarImagem("/duelo/sprites/faixa_alerta.png");

    private ComponentesInterface() {
    }

    public static Font fonteMono(double tamanho, FontWeight peso) {
        return Font.font(FAMILIA_MONOSPACADA, peso, tamanho);
    }

    public static Button botaoPrincipal(String texto, Runnable acao) {
        Button botao = new Button(texto);
        botao.getStyleClass().add("botao-principal-guerra");
        botao.setFont(fonteMono(15, FontWeight.BOLD));
        botao.setMaxWidth(Double.MAX_VALUE);
        botao.setPrefWidth(300);
        botao.setMinHeight(42);
        botao.setOnAction(evento -> {
            GerenciadorAudio.obterInstancia().tocar(Som.CLIQUE);
            acao.run();
        });
        return botao;
    }

    public static Button botaoSecundario(String texto, Runnable acao) {
        Button botao = new Button(texto);
        botao.getStyleClass().add("botao-secundario-guerra");
        botao.setFont(fonteMono(13, FontWeight.BOLD));
        botao.setMaxWidth(Double.MAX_VALUE);
        botao.setPrefWidth(300);
        botao.setMinHeight(36);
        botao.setOnAction(evento -> {
            GerenciadorAudio.obterInstancia().tocar(Som.CLIQUE);
            acao.run();
        });
        return botao;
    }

    public static Label rotulo(String texto, double tamanho, FontWeight peso, String classeEstilo) {
        Label etiqueta = new Label(texto);
        etiqueta.setFont(fonteMono(tamanho, peso));
        if (classeEstilo != null) {
            etiqueta.getStyleClass().add(classeEstilo);
        }
        return etiqueta;
    }

    public static VBox painelGuerra(double larguraMaxima, String... classesExtras) {
        VBox painel = new VBox(10);
        painel.setAlignment(Pos.CENTER);
        painel.setMaxWidth(larguraMaxima);
        painel.setMaxHeight(Region.USE_PREF_SIZE);
        painel.setPadding(new Insets(20, 30, 20, 30));
        painel.getStyleClass().add("painel-guerra");
        for (String classe : classesExtras) {
            if (classe != null && !classe.isBlank()) {
                painel.getStyleClass().add(classe);
            }
        }
        return painel;
    }

    public static ImageView faixaAlerta(double largura, double altura) {
        ImageView vista = new ImageView(IMAGEM_FAIXA_ALERTA);
        if (IMAGEM_FAIXA_ALERTA != null) {
            double recorteLargura = Math.min(IMAGEM_FAIXA_ALERTA.getWidth(), Math.max(16, largura));
            vista.setViewport(new Rectangle2D(0, 0, recorteLargura, IMAGEM_FAIXA_ALERTA.getHeight()));
        }
        vista.setFitWidth(largura);
        vista.setFitHeight(altura);
        vista.setPreserveRatio(false);
        vista.setSmooth(false);
        return vista;
    }

    public static HBox linhaInformacao(String textoRotulo, String textoValor) {
        Label esquerda = rotulo(textoRotulo, 12, FontWeight.BOLD, "texto-corpo");
        Label direita = rotulo(textoValor, 12, FontWeight.BOLD, "texto-tecla");
        Region espacador = new Region();
        HBox.setHgrow(espacador, Priority.ALWAYS);

        HBox linha = new HBox(12, esquerda, espacador, direita);
        linha.setAlignment(Pos.CENTER_LEFT);
        linha.setMaxWidth(Double.MAX_VALUE);
        linha.setPadding(new Insets(8, 12, 8, 12));
        linha.getStyleClass().add("linha-controle");
        return linha;
    }

    public static Region espacador(double altura) {
        Region regiao = new Region();
        regiao.setMinHeight(altura);
        regiao.setPrefHeight(altura);
        return regiao;
    }

    public static ImageView fundoComando(double largura, double altura) {
        ImageView vista = new ImageView(IMAGEM_FUNDO_COMANDO);
        vista.setFitWidth(largura);
        vista.setFitHeight(altura);
        vista.setPreserveRatio(false);
        return vista;
    }

    static Image carregarImagem(String caminhoRecurso) {
        URL recurso = ComponentesInterface.class.getResource(caminhoRecurso);
        return recurso == null ? null : new Image(recurso.toExternalForm(), false);
    }
}
