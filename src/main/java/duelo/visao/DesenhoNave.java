package duelo.visao;

import duelo.configuracao.ModeloNave;
import duelo.modelo.Nave;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

import java.util.EnumMap;
import java.util.Map;

/**
 * Carrega e desenha as folhas de sprites das aeronaves em /duelo/sprites/.
 */
public final class DesenhoNave {

    private static final double TAMANHO_DESENHO_BASE = 64;
    private static final double TAMANHO_DESENHO_MOVIMENTO = 80;

    private static final int COLUNAS_INCLINACAO = 5;
    private static final int LINHAS_PROPULSAO = 12; // 3 regimes x 4 quadros de animação
    private static final int QUADROS_POR_REGIME = 4;
    private static final int TAMANHO_CELULA = 40;

    private static final double LIMIAR_INCLINACAO_LEVE = 0.22;
    private static final double LIMIAR_INCLINACAO_FORTE = 0.68;
    private static final double LIMIAR_PROPULSAO = 0.30;

    private static final Map<ModeloNave, Image> SPRITES_BASE = new EnumMap<>(ModeloNave.class);
    private static final Map<ModeloNave, Image[][]> QUADROS_NORMAIS = new EnumMap<>(ModeloNave.class);
    private static final Map<ModeloNave, Image[][]> QUADROS_ESGOTADOS = new EnumMap<>(ModeloNave.class);
    private static final Map<ModeloNave, Image[][]> QUADROS_CLARAO = new EnumMap<>(ModeloNave.class);

    private DesenhoNave() {
    }

    /** Retorna a imagem base 32x32 da sprite. */
    public static Image obterImagem(ModeloNave modelo) {
        return SPRITES_BASE.computeIfAbsent(modelo,
                m -> ComponentesInterface.carregarImagem(m.getCaminhoRecurso()));
    }

    /** Retorna um quadro 40x40 específico da folha de animação (usado também na prévia animada do Hangar). */
    public static Image obterQuadroAnimado(ModeloNave modelo, double inclinacao, double propulsao, double tempo) {
        Image quadro = obterQuadro(modelo, inclinacao, propulsao, tempo, ModoCor.NORMAL);
        return quadro != null ? quadro : obterImagem(modelo);
    }

    /** Deslocamento longitudinal (em pixels da arena) do bico conforme o estado de propulsão atual. */
    public static double deslocamentoLongitudinalArena(double propulsao) {
        if (propulsao >= LIMIAR_PROPULSAO) {
            return 4.0;
        }
        if (propulsao <= -LIMIAR_PROPULSAO) {
            return -4.0;
        }
        return 0.0;
    }

    /** Desenha a nave animada conforme sua inclinação lateral, propulsão e tempo atual. */
    public static void desenhar(GraphicsContext contexto, Nave nave, ModeloNave modelo,
                                double tempo, double opacidade, boolean esgotada) {
        desenhar(contexto, nave.getX(), nave.getY(), nave.getAnguloMira(), modelo,
                nave.getInclinacaoVisual(), nave.getPropulsaoVisual(), tempo, opacidade, esgotada);
    }

    /** Desenha a sprite da nave com parâmetros explícitos de inclinação (-1..1) e propulsão (-1..1). */
    public static void desenhar(GraphicsContext contexto, double x, double y, double angulo,
                                ModeloNave modelo, double inclinacao, double propulsao,
                                double tempo, double opacidade, boolean esgotada) {
        double flutuacaoX = Math.sin(tempo * 3.4) * 1.1;
        double flutuacaoY = Math.cos(tempo * 4.6) * 0.9;
        double oscilacaoAngulo = Math.sin(tempo * 2.9) * Math.toRadians(0.9);

        Image quadro = obterQuadro(modelo, inclinacao, propulsao, tempo, esgotada ? ModoCor.ESGOTADA : ModoCor.NORMAL);
        if (quadro != null) {
            desenharImagem(contexto, x + flutuacaoX, y + flutuacaoY, angulo + oscilacaoAngulo,
                    quadro, TAMANHO_DESENHO_MOVIMENTO, opacidade);
        } else {
            desenharImagem(contexto, x + flutuacaoX, y + flutuacaoY, angulo + oscilacaoAngulo,
                    obterImagem(modelo), TAMANHO_DESENHO_BASE, opacidade);
        }
    }

    /** Desenha a sprite de clarão branco correspondente ao quadro atual da nave ao receber impacto. */
    public static void desenharClarao(GraphicsContext contexto, Nave nave, ModeloNave modelo,
                                      double tempo, double opacidade) {
        double flutuacaoX = Math.sin(tempo * 3.4) * 1.1;
        double flutuacaoY = Math.cos(tempo * 4.6) * 0.9;
        double oscilacaoAngulo = Math.sin(tempo * 2.9) * Math.toRadians(0.9);

        Image quadro = obterQuadro(modelo, nave.getInclinacaoVisual(), nave.getPropulsaoVisual(), tempo, ModoCor.CLARAO);
        if (quadro != null) {
            desenharImagem(contexto, nave.getX() + flutuacaoX, nave.getY() + flutuacaoY,
                    nave.getAnguloMira() + oscilacaoAngulo, quadro, TAMANHO_DESENHO_MOVIMENTO, opacidade);
        }
    }

    private enum ModoCor {
        NORMAL, ESGOTADA, CLARAO
    }

    private static Image obterQuadro(ModeloNave modelo, double inclinacao, double propulsao,
                                     double tempo, ModoCor modoCor) {
        Image[][] grade = switch (modoCor) {
            case NORMAL -> QUADROS_NORMAIS.computeIfAbsent(modelo,
                    m -> recortarFolha(m.getCaminhoRecursoMovimento()));
            case ESGOTADA -> QUADROS_ESGOTADOS.computeIfAbsent(modelo,
                    m -> recortarFolha(m.getCaminhoRecursoMovimentoEsgotado()));
            case CLARAO -> QUADROS_CLARAO.computeIfAbsent(modelo,
                    m -> recortarFolha(m.getCaminhoRecursoMovimentoClarao()));
        };
        if (grade == null) {
            return null;
        }
        int coluna = calcularColunaInclinacao(inclinacao);
        int linha = calcularLinhaPropulsao(propulsao, tempo);
        return grade[linha][coluna];
    }

    private static int calcularColunaInclinacao(double inclinacao) {
        if (inclinacao <= -LIMIAR_INCLINACAO_FORTE) {
            return 0;
        }
        if (inclinacao <= -LIMIAR_INCLINACAO_LEVE) {
            return 1;
        }
        if (inclinacao >= LIMIAR_INCLINACAO_FORTE) {
            return 4;
        }
        if (inclinacao >= LIMIAR_INCLINACAO_LEVE) {
            return 3;
        }
        return 2;
    }

    private static int calcularLinhaPropulsao(double propulsao, double tempo) {
        if (propulsao >= LIMIAR_PROPULSAO) {
            int frame = ((int) (tempo * 16.0)) % QUADROS_POR_REGIME;
            return 4 + frame;
        }
        if (propulsao <= -LIMIAR_PROPULSAO) {
            int frame = ((int) (tempo * 14.0)) % QUADROS_POR_REGIME;
            return 8 + frame;
        }
        int frame = ((int) (tempo * 12.0)) % QUADROS_POR_REGIME;
        return frame;
    }

    private static Image[][] recortarFolha(String caminhoRecurso) {
        Image folha = ComponentesInterface.carregarImagem(caminhoRecurso);
        if (folha == null || folha.isError() || folha.getPixelReader() == null) {
            return null;
        }
        int larguraEsperada = COLUNAS_INCLINACAO * TAMANHO_CELULA;
        int alturaEsperada = LINHAS_PROPULSAO * TAMANHO_CELULA;
        if ((int) folha.getWidth() < larguraEsperada || (int) folha.getHeight() < alturaEsperada) {
            return null;
        }
        PixelReader leitor = folha.getPixelReader();
        Image[][] grade = new Image[LINHAS_PROPULSAO][COLUNAS_INCLINACAO];
        for (int linha = 0; linha < LINHAS_PROPULSAO; linha++) {
            for (int coluna = 0; coluna < COLUNAS_INCLINACAO; coluna++) {
                grade[linha][coluna] = new WritableImage(
                        leitor,
                        coluna * TAMANHO_CELULA,
                        linha * TAMANHO_CELULA,
                        TAMANHO_CELULA,
                        TAMANHO_CELULA);
            }
        }
        return grade;
    }

    private static void desenharImagem(GraphicsContext contexto, double x, double y, double angulo,
                                       Image imagem, double tamanho, double opacidade) {
        if (imagem == null || imagem.isError()) {
            return;
        }
        contexto.save();
        contexto.translate(x, y);
        contexto.rotate(Math.toDegrees(angulo + Math.PI / 2));
        contexto.setGlobalAlpha(opacidade);
        contexto.setImageSmoothing(false);
        contexto.drawImage(imagem, -tamanho / 2, -tamanho / 2, tamanho, tamanho);
        contexto.restore();
    }
}
