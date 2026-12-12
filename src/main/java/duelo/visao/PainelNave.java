package duelo.visao;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.modelo.Nave;
import duelo.modelo.ObservadorNave;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.FontWeight;

/**
 * Barra superior/inferior da partida com blindagem, energia, carga do míssil,
 * poder da classe e cronômetro.
 */
public class PainelNave extends HBox implements ObservadorNave {

    private static final double LARGURA_BARRA = 186;
    private static final double LARGURA_BARRA_HABILIDADE = 96;

    private final Color cor;
    private final Rectangle[] indicadoresVida = new Rectangle[ConfiguracaoJogo.VIDA_MAXIMA];
    private final Label textoVida;
    private Rectangle barraEnergia;
    private Rectangle barraCarga;
    private Label textoEnergia;
    private Label textoCarga;
    private Rectangle barraHabilidade;
    private Label textoHabilidade;
    private Label rotuloHabilidade;
    private Label rotuloCronometro;
    private final Label rotuloDireita;
    private int ultimoSegundoExibido = -1;

    /**
     * @param mostrarEnergia mostra energia e carga (só para o jogador;
     *                       a energia do inimigo é segredo)
     */
    public PainelNave(String titulo, Color cor, boolean mostrarEnergia, String textoDireita) {
        this.cor = cor;
        getStyleClass().addAll("painel-status", mostrarEnergia ? "painel-jogador" : "painel-inimigo");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(20);
        setPadding(new Insets(0, 34, 0, 34));
        setMinHeight(52);
        setPrefHeight(52);

        Label nome = ComponentesInterface.rotulo(titulo, 13, FontWeight.BOLD, null);
        nome.setTextFill(cor);
        textoVida = ComponentesInterface.rotulo("", 12, FontWeight.BOLD, "valor-painel");

        HBox caixaVida = new HBox(4);
        for (int i = 0; i < indicadoresVida.length; i++) {
            Rectangle quadrado = new Rectangle(12, 12);
            quadrado.setStroke(cor);
            quadrado.setStrokeWidth(1.5);
            indicadoresVida[i] = quadrado;
            caixaVida.getChildren().add(quadrado);
        }
        HBox linhaNome = new HBox(10, nome, textoVida);
        linhaNome.setAlignment(Pos.BASELINE_LEFT);
        getChildren().add(new VBox(4, linhaNome, caixaVida));

        if (mostrarEnergia) {
            textoEnergia = ComponentesInterface.rotulo("", 11, FontWeight.BOLD, "valor-painel");
            textoCarga = ComponentesInterface.rotulo("", 10, FontWeight.BOLD, "texto-painel-suave");
            barraEnergia = new Rectangle(LARGURA_BARRA, 9, cor);
            barraCarga = new Rectangle(0, 5, cor);
            Label rotuloEnergia = ComponentesInterface.rotulo("ENERGIA", 11, FontWeight.BOLD, "texto-painel-suave");
            Label rotuloCarga = ComponentesInterface.rotulo("MÍSSIL", 10, FontWeight.BOLD, "texto-painel-suave");
            HBox linhaEnergia = new HBox(8, rotuloEnergia, textoEnergia);
            HBox linhaCarga = new HBox(8, rotuloCarga, criarBarra(barraCarga, 5, 130), textoCarga);
            linhaCarga.setAlignment(Pos.CENTER_LEFT);
            getChildren().add(new VBox(3, linhaEnergia, criarBarra(barraEnergia, 9, LARGURA_BARRA), linhaCarga));

            rotuloHabilidade = ComponentesInterface.rotulo("PODER [SHIFT]", 10, FontWeight.BOLD, "texto-painel-suave");
            textoHabilidade = ComponentesInterface.rotulo("", 11, FontWeight.BOLD, "valor-painel");
            barraHabilidade = new Rectangle(0, 9, cor);
            getChildren().add(new VBox(3, rotuloHabilidade, criarBarra(barraHabilidade, 9, LARGURA_BARRA_HABILIDADE), textoHabilidade));
        } else {
            Label oculta = ComponentesInterface.rotulo("RADAR: ALVO OCULTO", 11, FontWeight.BOLD, "status-radar");
            getChildren().add(oculta);
        }

        Region espacador = new Region();
        HBox.setHgrow(espacador, Priority.ALWAYS);

        if (!mostrarEnergia) {
            rotuloCronometro = ComponentesInterface.rotulo("00:00", 15, FontWeight.BOLD, "cronometro-painel");
            Region espacadorDireita = new Region();
            HBox.setHgrow(espacadorDireita, Priority.ALWAYS);
            rotuloDireita = ComponentesInterface.rotulo(textoDireita, 11, FontWeight.BOLD, "selo-painel");
            getChildren().addAll(espacador, rotuloCronometro, espacadorDireita, rotuloDireita);
        } else {
            rotuloDireita = ComponentesInterface.rotulo(textoDireita, 11, FontWeight.NORMAL, "texto-painel-suave");
            getChildren().addAll(espacador, rotuloDireita);
        }
    }

    /** Atualiza o selo informativo exibido à direita do painel (ex.: ping da LAN). */
    public void atualizarTextoDireita(String novoTexto) {
        if (novoTexto != null && !novoTexto.equals(rotuloDireita.getText())) {
            rotuloDireita.setText(novoTexto);
        }
    }

    /** Atualiza o cronômetro de voo exibido no painel superior apenas quando muda o segundo. */
    public void atualizarCronometro(int totalSegundos) {
        if (rotuloCronometro == null || totalSegundos == ultimoSegundoExibido) {
            return;
        }
        ultimoSegundoExibido = Math.max(0, totalSegundos);
        rotuloCronometro.setText(String.format("%02d:%02d", ultimoSegundoExibido / 60, ultimoSegundoExibido % 60));
    }

    private StackPane criarBarra(Rectangle preenchimento, double altura, double largura) {
        Rectangle fundo = new Rectangle(largura, altura, Cores.FUNDO_BARRA);
        fundo.setStroke(Cores.BORDA_BARRA);
        StackPane barra = new StackPane(fundo, preenchimento);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.setMaxWidth(largura);
        preenchimento.setUserData(largura);
        return barra;
    }

    @Override
    public void aoMudarVida(Nave nave) {
        for (int i = 0; i < indicadoresVida.length; i++) {
            indicadoresVida[i].setFill(i < nave.getVida() ? cor : Color.TRANSPARENT);
            indicadoresVida[i].setOpacity(i < nave.getVida() ? 1 : 0.35);
        }
        textoVida.setText(nave.getVida() + "/" + nave.getVidaMaxima());
    }

    @Override
    public void aoMudarEnergia(Nave nave) {
        if (barraEnergia == null) {
            return;
        }
        double proporcao = nave.getEnergia() / nave.getEnergiaMaxima();
        barraEnergia.setWidth(LARGURA_BARRA * proporcao);
        if (nave.estaEsgotada()) {
            barraEnergia.setFill(Cores.ESGOTADO);
            textoEnergia.setText("RECARREGANDO...");
            textoEnergia.setTextFill(Cores.ESGOTADO);
        } else {
            barraEnergia.setFill(cor);
            textoEnergia.setText((int) nave.getEnergia() + "/" + (int) nave.getEnergiaMaxima());
            textoEnergia.setTextFill(Cores.TEXTO_PAINEL);
        }
    }

    @Override
    public void aoMudarHabilidade(Nave nave) {
        if (barraHabilidade == null) {
            return;
        }
        String nomePoder = nave.getClasse().getHabilidade();
        if (!rotuloHabilidade.getText().startsWith(nomePoder)) {
            rotuloHabilidade.setText(nomePoder + " [SHIFT]");
        }
        double recarga = nave.getRecargaHabilidade();
        double proporcao = 1 - recarga / nave.getRecargaHabilidadeMaxima();
        barraHabilidade.setWidth(LARGURA_BARRA_HABILIDADE * Math.max(0, Math.min(1, proporcao)));
        if (recarga <= 0) {
            barraHabilidade.setFill(Color.web("#fbf236"));
            textoHabilidade.setText("PRONTO");
            textoHabilidade.setTextFill(Color.web("#fbf236"));
        } else {
            barraHabilidade.setFill(Cores.ESGOTADO);
            textoHabilidade.setText(String.format("%.1fs", recarga));
            textoHabilidade.setTextFill(Cores.TEXTO_PAINEL_SUAVE);
        }
    }

    @Override
    public void aoMudarCarga(Nave nave) {
        if (barraCarga == null) {
            return;
        }
        double largura = (double) barraCarga.getUserData();
        barraCarga.setWidth(largura * nave.getCarga());
        int potencia = nave.getPotenciaCarga();
        if (potencia >= ConfiguracaoJogo.DANO_CARREGADO_MAXIMO) {
            barraCarga.setFill(Color.WHITE);
            textoCarga.setText("x" + potencia + " MÁX");
            textoCarga.setTextFill(Color.WHITE);
        } else if (potencia >= ConfiguracaoJogo.DANO_CARREGADO_MINIMO) {
            barraCarga.setFill(Cores.FRONTEIRA_AMBAR);
            textoCarga.setText("x" + potencia);
            textoCarga.setTextFill(Color.web("#fbf236"));
        } else if (nave.estaCarregando() && nave.getCarga() > 0) {
            barraCarga.setFill(Cores.FOGO_EXPLOSAO);
            textoCarga.setText("...");
            textoCarga.setTextFill(Cores.TEXTO_PAINEL_SUAVE);
        } else {
            barraCarga.setFill(cor);
            textoCarga.setText("");
        }
    }
}
