package duelo.visao;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.configuracao.Fase;
import duelo.configuracao.ModeloNave;
import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.modelo.Projetil;
import duelo.modelo.TipoDisparo;
import duelo.nucleo.Mundo;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.HashMap;
import java.util.Map;

/**
 * Renderiza o mapa rolante, as nuvens, as naves e os projéteis da partida.
 */
public class Renderizador {

    public static final double DESLOCAMENTO_X = (TelaJogo.LARGURA_TELA - ConfiguracaoJogo.LARGURA_ARENA) / 2;
    public static final double DESLOCAMENTO_Y = (TelaJogo.ALTURA_TELA - ConfiguracaoJogo.ALTURA_ARENA) / 2;

    private static final double LARGURA = ConfiguracaoJogo.LARGURA_ARENA;
    private static final double ALTURA = ConfiguracaoJogo.ALTURA_ARENA;
    private static final double CENTRO = ConfiguracaoJogo.Y_LINHA_CENTRAL;

    private static final double VELOCIDADE_MAPA_BASE = 76.0;
    private static final double FATOR_PARALAXE_NUVENS = 1.52;

    // Imagens do cenário e HUD da arena
    private static final Image IMAGEM_MOLDURA_EXTERNA =
            ComponentesInterface.carregarImagem("/duelo/sprites/fundo_externo.png");
    private static final Map<String, Image> CACHE_CENARIO = new HashMap<>();
    private static final Image IMAGEM_ARENA_SOBREPOSICAO =
            ComponentesInterface.carregarImagem("/duelo/sprites/arena_sobreposicao.png");

    // Sprites de armamentos, rastros e indicadores do caça
    private static final Image SPRITE_MISSIL =
            ComponentesInterface.carregarImagem("/duelo/sprites/missil.png");
    private static final Image SPRITE_MISSIL_ANIM =
            ComponentesInterface.carregarImagem("/duelo/sprites/missil_anim.png");
    private static final Image SPRITE_CLUSTER =
            ComponentesInterface.carregarImagem("/duelo/sprites/cluster.png");
    private static final Image SPRITE_BALA_JOGADOR =
            ComponentesInterface.carregarImagem("/duelo/sprites/bala_jogador.png");
    private static final Image SPRITE_BALA_INIMIGO =
            ComponentesInterface.carregarImagem("/duelo/sprites/bala_inimigo.png");
    private static final Image SPRITE_RASTRO_FUMACA =
            ComponentesInterface.carregarImagem("/duelo/sprites/rastro_fumaca.png");
    private static final Image SPRITE_RASTRO_BALA_JOGADOR =
            ComponentesInterface.carregarImagem("/duelo/sprites/rastro_bala_jogador.png");
    private static final Image SPRITE_RASTRO_BALA_INIMIGO =
            ComponentesInterface.carregarImagem("/duelo/sprites/rastro_bala_inimigo.png");
    private static final Image SPRITE_MIRA_PONTO =
            ComponentesInterface.carregarImagem("/duelo/sprites/mira_ponto.png");
    private static final Image SPRITE_ANEL_CARGA =
            ComponentesInterface.carregarImagem("/duelo/sprites/anel_carga.png");
    private static final Image SPRITE_ANEL_RECARGA =
            ComponentesInterface.carregarImagem("/duelo/sprites/anel_recarga.png");

    private static final double LARGURA_BALA = 10;
    private static final double ALTURA_BALA = 20;
    private static final int QUADROS_MISSIL = 4;
    private static final int LARGURA_QUADRO_MISSIL = 11;
    private static final int ALTURA_QUADRO_MISSIL = 22;
    private static final double PROPORCAO_MISSIL_CORPO = 11.0 / 16.0;
    private static final double PROPORCAO_MISSIL_COM_CHAMA = 22.0 / 16.0;

    private final GraphicsContext contexto;
    private final double largura;
    private final double altura;
    private final Font fontePotencia = ComponentesInterface.fonteMono(11, FontWeight.BOLD);
    private double tempo;
    private double distanciaVoo;

    public Renderizador(GraphicsContext contexto, double largura, double altura) {
        this.contexto = contexto;
        this.largura = largura;
        this.altura = altura;
    }

    public void renderizar(Mundo mundo, CamadaEfeitos efeitos, double deltaTempo) {
        tempo += deltaTempo;
        double propulsao = mundo.getJogador().estaViva() ? mundo.getJogador().getPropulsaoVisual() : 0;
        double velocidadeMapa = VELOCIDADE_MAPA_BASE + propulsao * 18.0;
        distanciaVoo += velocidadeMapa * deltaTempo;

        contexto.setImageSmoothing(false);
        if (IMAGEM_MOLDURA_EXTERNA != null && !IMAGEM_MOLDURA_EXTERNA.isError()) {
            contexto.drawImage(IMAGEM_MOLDURA_EXTERNA, 0, 0, largura, altura);
        }

        contexto.save();
        contexto.translate(DESLOCAMENTO_X, DESLOCAMENTO_Y);
        desenharArena();
        for (Projetil projetil : mundo.getProjeteis()) {
            desenharProjetil(projetil);
        }
        desenharJogador(mundo.getJogador());

        Nave inimigo = mundo.getInimigo();
        if (mundo.terminou() && inimigo.estaViva()) {
            ModeloNave modeloInimigo = ConfiguracoesPartida.obterInstancia().getModeloInimigo();
            DesenhoNave.desenhar(contexto, inimigo, modeloInimigo, tempo, 1, false);
        }
        efeitos.desenhar(contexto);
        contexto.restore();
    }

    private void desenharArena() {
        contexto.save();
        contexto.beginPath();
        contexto.rect(0, 0, LARGURA, ALTURA);
        contexto.clip();
        contexto.setImageSmoothing(false);

        Fase fase = ConfiguracoesPartida.obterInstancia().getFase();
        desenharCamadaRolante(obterImagemCenario(fase.getCaminhoTerreno()), distanciaVoo);
        desenharCamadaRolante(obterImagemCenario(fase.getCaminhoNuvens()), distanciaVoo * FATOR_PARALAXE_NUVENS);

        if (IMAGEM_ARENA_SOBREPOSICAO != null && !IMAGEM_ARENA_SOBREPOSICAO.isError()) {
            contexto.drawImage(IMAGEM_ARENA_SOBREPOSICAO, 0, 0, LARGURA, ALTURA);
        }
        contexto.restore();
    }

    private static Image obterImagemCenario(String caminho) {
        if (caminho == null) {
            return null;
        }
        return CACHE_CENARIO.computeIfAbsent(caminho, ComponentesInterface::carregarImagem);
    }

    private void desenharCamadaRolante(Image imagem, double deslocamento) {
        if (imagem == null || imagem.isError()) {
            return;
        }
        double larguraImagem = imagem.getWidth();
        if (larguraImagem <= 0) {
            return;
        }
        double alturaImagem = imagem.getHeight() * (LARGURA / larguraImagem);
        if (alturaImagem <= 0) {
            return;
        }
        double y = Math.floor(deslocamento % alturaImagem);
        if (y < 0) {
            y += alturaImagem;
        }
        contexto.drawImage(imagem, 0, y - alturaImagem, LARGURA, alturaImagem);
        contexto.drawImage(imagem, 0, y, LARGURA, alturaImagem);
    }

    private void desenharProjetil(Projetil projetil) {
        boolean jogador = projetil.getDono() == Lado.JOGADOR;
        boolean carregado = projetil.getTipo() == TipoDisparo.CARREGADO;
        double x = projetil.getX();
        double y = projetil.getY();
        if (!jogador && y < CENTRO) {
            return;
        }
        double angulo = Math.atan2(projetil.getVelocidadeY(), projetil.getVelocidadeX());

        if (!jogador) {
            contexto.save();
            contexto.beginPath();
            contexto.rect(0, CENTRO, LARGURA, ALTURA - CENTRO);
            contexto.clip();
        }

        contexto.setImageSmoothing(false);
        if (carregado) {
            double raio = projetil.getRaio();
            double alturaCorpo = raio * 2.5;
            double larguraMissil = alturaCorpo * PROPORCAO_MISSIL_CORPO;
            double alturaTotal = alturaCorpo * PROPORCAO_MISSIL_COM_CHAMA;

            // Rastro de fumaça usando os 4 quadros da sprite rastro_fumaca.png
            if (SPRITE_RASTRO_FUMACA != null && !SPRITE_RASTRO_FUMACA.isError()) {
                double escalaFumaca = Math.max(0.85, raio / 15.0);
                int qtdRastro = projetil.getQuantidadeRastro();
                for (int i = 0; i < qtdRastro; i++) {
                    int quadroFumaca = Math.min(3, (i * 4) / Math.max(1, Projetil.TAMANHO_RASTRO));
                    double tam = (10 + i * 1.1) * escalaFumaca;
                    contexto.drawImage(
                            SPRITE_RASTRO_FUMACA,
                            quadroFumaca * 12, 0, 12, 12,
                            projetil.getRastroX(i) - tam / 2,
                            projetil.getRastroY(i) - tam / 2,
                            tam, tam);
                }
            }

            // Míssil animado com 4 quadros de chama na própria folha de sprite
            if (SPRITE_MISSIL_ANIM != null && !SPRITE_MISSIL_ANIM.isError()) {
                int quadro = ((int) (tempo * 18.0)) % QUADROS_MISSIL;
                contexto.save();
                contexto.translate(x, y);
                contexto.rotate(Math.toDegrees(angulo + Math.PI / 2));
                contexto.setImageSmoothing(false);
                contexto.drawImage(
                        SPRITE_MISSIL_ANIM,
                        quadro * LARGURA_QUADRO_MISSIL, 0, LARGURA_QUADRO_MISSIL, ALTURA_QUADRO_MISSIL,
                        -larguraMissil / 2, -alturaCorpo / 2, larguraMissil, alturaTotal);
                contexto.restore();
            }

            contexto.save();
            contexto.setFont(fontePotencia);
            contexto.setTextAlign(TextAlignment.CENTER);
            contexto.setTextBaseline(VPos.CENTER);
            contexto.setFill(Color.color(0, 0, 0, 0.78));
            contexto.fillText("x" + projetil.getVida(), x + 1, y + raio + 11);
            contexto.setFill(jogador ? Color.web("#fbf236") : Color.web("#ff6b57"));
            contexto.fillText("x" + projetil.getVida(), x, y + raio + 10);
            contexto.restore();
        } else {
            Image spriteRastro = jogador ? SPRITE_RASTRO_BALA_JOGADOR : SPRITE_RASTRO_BALA_INIMIGO;
            if (spriteRastro != null && !spriteRastro.isError()) {
                for (int i = 0; i < Math.min(4, projetil.getQuantidadeRastro()); i++) {
                    double tam = 6.0 - i;
                    contexto.drawImage(
                            spriteRastro,
                            projetil.getRastroX(i) - tam / 2,
                            projetil.getRastroY(i) - tam / 2,
                            tam, tam);
                }
            }

            if (projetil.getTipo() == TipoDisparo.CLUSTER) {
                if (SPRITE_CLUSTER != null && !SPRITE_CLUSTER.isError()) {
                    int quadro = ((int) (tempo * 14.0)) % 4;
                    double tam = 24;
                    contexto.drawImage(
                            SPRITE_CLUSTER,
                            quadro * 16, 0, 16, 16,
                            x - tam / 2, y - tam / 2, tam, tam);
                }
            } else {
                Image spriteBala = jogador ? SPRITE_BALA_JOGADOR : SPRITE_BALA_INIMIGO;
                if (spriteBala != null && !spriteBala.isError()) {
                    contexto.save();
                    contexto.translate(x, y);
                    contexto.rotate(Math.toDegrees(angulo + Math.PI / 2));
                    contexto.setImageSmoothing(false);
                    contexto.drawImage(spriteBala, -LARGURA_BALA / 2, -ALTURA_BALA / 2, LARGURA_BALA, ALTURA_BALA);
                    contexto.restore();
                }
            }
        }

        if (!jogador) {
            contexto.restore();
        }
    }

    private void desenharJogador(Nave nave) {
        if (!nave.estaViva()) {
            return;
        }
        double x = nave.getX();
        double y = nave.getY();
        double angulo = nave.getAnguloMira();
        double cosseno = Math.cos(angulo);
        double seno = Math.sin(angulo);

        // Pontos da guia de mira usando sprite
        if (SPRITE_MIRA_PONTO != null && !SPRITE_MIRA_PONTO.isError()) {
            for (double distancia = 40; distancia <= 146; distancia += 14) {
                contexto.drawImage(SPRITE_MIRA_PONTO,
                        x + cosseno * distancia - 2.5,
                        y + seno * distancia - 2.5,
                        5, 5);
            }
        }

        // Prévia de carregamento no bico usando sprites (anel_carga.png + missil.png)
        if (nave.estaCarregando() && nave.getCarga() > 0) {
            double carga = nave.getCarga();
            int potencia = nave.getPotenciaCarga();
            double deslocBico = DesenhoNave.deslocamentoLongitudinalArena(nave.getPropulsaoVisual());
            double bicoX = nave.getBicoX() + cosseno * deslocBico;
            double bicoY = nave.getBicoY() + seno * deslocBico;
            double diametroAnel = (potencia >= ConfiguracaoJogo.DANO_CARREGADO_MINIMO
                    ? Projetil.calcularRaioCarregado(potencia) * 0.80
                    : 8 + 12 * carga) * 2;

            if (SPRITE_ANEL_CARGA != null && !SPRITE_ANEL_CARGA.isError()) {
                int quadroAnel = potencia >= ConfiguracaoJogo.DANO_CARREGADO_MAXIMO
                        ? 3
                        : (((int) (tempo * 12.0)) % 3);
                contexto.drawImage(
                        SPRITE_ANEL_CARGA,
                        quadroAnel * 32, 0, 32, 32,
                        bicoX - diametroAnel / 2, bicoY - diametroAnel / 2,
                        diametroAnel, diametroAnel);
            }

            if (potencia >= ConfiguracaoJogo.DANO_CARREGADO_MINIMO && SPRITE_MISSIL != null && !SPRITE_MISSIL.isError()) {
                double alturaPrevia = Projetil.calcularRaioCarregado(potencia) * 2.1;
                double larguraPrevia = alturaPrevia * PROPORCAO_MISSIL_CORPO;
                contexto.save();
                contexto.translate(bicoX + cosseno * (alturaPrevia * 0.28), bicoY + seno * (alturaPrevia * 0.28));
                contexto.rotate(Math.toDegrees(angulo + Math.PI / 2));
                contexto.setGlobalAlpha(0.78);
                contexto.setImageSmoothing(false);
                contexto.drawImage(SPRITE_MISSIL, -larguraPrevia / 2, -alturaPrevia / 2, larguraPrevia, alturaPrevia);
                contexto.restore();
            }
        }

        // Indicador de recarga quando esgotada usando os 8 quadros da sprite anel_recarga.png
        if (nave.estaEsgotada() && SPRITE_ANEL_RECARGA != null && !SPRITE_ANEL_RECARGA.isError()) {
            double proporcao = nave.getEnergia() / nave.getEnergiaMaxima();
            int quadroRecarga = Math.max(0, Math.min(7, (int) (proporcao * 8)));
            contexto.drawImage(
                    SPRITE_ANEL_RECARGA,
                    quadroRecarga * 40, 0, 40, 40,
                    x - 40, y - 40, 80, 80);
        }

        ModeloNave modeloJogador = ConfiguracoesPartida.obterInstancia().getModeloJogador();
        DesenhoNave.desenhar(contexto, nave, modeloJogador, tempo, 1, nave.estaEsgotada());
        if (nave.getClaraoImpacto() > 0) {
            DesenhoNave.desenharClarao(contexto, nave, modeloJogador, tempo,
                    nave.getClaraoImpacto() / 0.25 * 0.85);
        }
    }
}
