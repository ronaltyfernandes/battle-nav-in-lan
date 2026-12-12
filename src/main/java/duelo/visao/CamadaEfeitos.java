package duelo.visao;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.configuracao.ModeloNave;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.eventos.OuvinteEventoJogo;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.modelo.Projetil;
import duelo.modelo.TipoDisparo;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

import java.util.ArrayList;
import java.util.List;

/**
 * Camada de animações de combate reproduzidas exclusivamente a partir de folhas de sprites PNG
 * (explosões, impactos, clarão de boca do canhão, cortina de flares e trava de radar).
 */
public class CamadaEfeitos implements OuvinteEventoJogo {

    private static final Image FOLHA_EXPLOSAO = ComponentesInterface.carregarImagem("/duelo/sprites/explosao.png");
    private static final int QUADROS_EXPLOSAO = 8;
    private static final int TAMANHO_QUADRO_EXPLOSAO = 48;

    private static final Image FOLHA_IMPACTO = ComponentesInterface.carregarImagem("/duelo/sprites/impacto.png");
    private static final int QUADROS_IMPACTO = 6;
    private static final int TAMANHO_QUADRO_IMPACTO = 24;

    private static final Image FOLHA_DISPARO = ComponentesInterface.carregarImagem("/duelo/sprites/disparo_boca.png");
    private static final int QUADROS_DISPARO = 4;
    private static final int TAMANHO_QUADRO_DISPARO = 16;

    private static final Image FOLHA_FLARES = ComponentesInterface.carregarImagem("/duelo/sprites/flares_efeito.png");
    private static final int QUADROS_FLARES = 6;
    private static final int TAMANHO_QUADRO_FLARES = 64;

    private static final Image FOLHA_TRAVA = ComponentesInterface.carregarImagem("/duelo/sprites/trava_alvo.png");
    private static final int QUADROS_TRAVA = 2;
    private static final int TAMANHO_QUADRO_TRAVA = 76;

    private final List<Efeito> efeitos = new ArrayList<>();
    private double tempo;

    public CamadaEfeitos() {
        BarramentoEventos.obterInstancia().inscrever(this,
                TipoEventoJogo.PROJETIL_DISPARADO,
                TipoEventoJogo.PROJETIL_ANULADO,
                TipoEventoJogo.NAVE_ATINGIDA,
                TipoEventoJogo.NAVE_DESTRUIDA,
                TipoEventoJogo.HABILIDADE_ATIVADA);
    }

    @Override
    public void aoOcorrerEvento(EventoJogo evento) {
        switch (evento.getTipo()) {
            case PROJETIL_DISPARADO -> aoDisparar(evento.getProjetil());
            case PROJETIL_ANULADO -> efeitos.add(new AnimacaoSprite(
                    FOLHA_IMPACTO, QUADROS_IMPACTO, TAMANHO_QUADRO_IMPACTO,
                    evento.getX(), evento.getY(), 42, 0.28));
            case NAVE_ATINGIDA -> aoAtingir(evento.getNave(), evento.getProjetil());
            case NAVE_DESTRUIDA -> aoDestruir(evento.getNave());
            case HABILIDADE_ATIVADA -> aoUsarHabilidade(evento.getNave());
            default -> {
            }
        }
    }

    private void aoUsarHabilidade(Nave nave) {
        if (nave.getLado() != Lado.JOGADOR) {
            return;
        }
        switch (nave.getClasse()) {
            case INTERCEPTORA -> efeitos.add(new AnimacaoSprite(
                    FOLHA_FLARES, QUADROS_FLARES, TAMANHO_QUADRO_FLARES,
                    nave.getX(), nave.getY(), ConfiguracaoJogo.FLARES_RAIO * 2, 0.55));
            case ASSALTO -> efeitos.add(new AnimacaoSprite(
                    FOLHA_DISPARO, QUADROS_DISPARO, TAMANHO_QUADRO_DISPARO,
                    nave.getBicoX(), nave.getBicoY(), 44, 0.24));
        }
    }

    private void aoDisparar(Projetil projetil) {
        if (projetil.getDono() == Lado.JOGADOR) {
            boolean pesado = projetil.getTipo() != TipoDisparo.NORMAL;
            double tamanho = pesado ? 36 : 24;
            efeitos.add(new AnimacaoSprite(
                    FOLHA_DISPARO, QUADROS_DISPARO, TAMANHO_QUADRO_DISPARO,
                    projetil.getOrigemX(), projetil.getOrigemY(), tamanho, 0.16));
        }
    }

    private void aoAtingir(Nave nave, Projetil projetil) {
        efeitos.add(new AnimacaoSprite(
                FOLHA_IMPACTO, QUADROS_IMPACTO, TAMANHO_QUADRO_IMPACTO,
                projetil.getX(), projetil.getY(), 56, 0.42));
        if (nave.getLado() == Lado.INIMIGO) {
            efeitos.add(new VultoInimigo(nave.getX(), nave.getY(), nave.getAnguloMira(),
                    nave.getInclinacaoVisual(), nave.getPropulsaoVisual(), 0.8));
        }
    }

    private void aoDestruir(Nave nave) {
        if (nave.getLado() == Lado.INIMIGO) {
            efeitos.add(new VultoInimigo(nave.getX(), nave.getY(), nave.getAnguloMira(),
                    nave.getInclinacaoVisual(), nave.getPropulsaoVisual(), 1.6));
        }
        efeitos.add(new AnimacaoSprite(
                FOLHA_EXPLOSAO, QUADROS_EXPLOSAO, TAMANHO_QUADRO_EXPLOSAO,
                nave.getX(), nave.getY(), 132, 1.15));
    }

    public void atualizar(double deltaTempo) {
        tempo += deltaTempo;
        for (Efeito efeito : efeitos) {
            efeito.atualizar(deltaTempo);
        }
        efeitos.removeIf(Efeito::terminou);
    }

    public void desenhar(GraphicsContext contexto) {
        for (Efeito efeito : efeitos) {
            efeito.desenhar(contexto, tempo);
        }
    }

    public void encerrar() {
        BarramentoEventos.obterInstancia().desinscrever(this);
        efeitos.clear();
    }

    private abstract static class Efeito {
        protected final double duracao;
        protected double idade;

        Efeito(double duracao) {
            this.duracao = duracao;
        }

        void atualizar(double deltaTempo) {
            idade += deltaTempo;
        }

        boolean terminou() {
            return idade >= duracao;
        }

        double progresso() {
            return Math.min(1, idade / duracao);
        }

        abstract void desenhar(GraphicsContext contexto, double tempo);
    }

    /** Reproduz os quadros de uma folha de sprites horizontal do início ao fim da duração. */
    private static class AnimacaoSprite extends Efeito {
        private final Image folha;
        private final int totalQuadros;
        private final int tamanhoQuadro;
        private final double x;
        private final double y;
        private final double tamanhoDesenho;

        AnimacaoSprite(Image folha, int totalQuadros, int tamanhoQuadro,
                       double x, double y, double tamanhoDesenho, double duracao) {
            super(duracao);
            this.folha = folha;
            this.totalQuadros = totalQuadros;
            this.tamanhoQuadro = tamanhoQuadro;
            this.x = x;
            this.y = y;
            this.tamanhoDesenho = tamanhoDesenho;
        }

        @Override
        void desenhar(GraphicsContext contexto, double tempo) {
            if (folha == null || folha.isError()) {
                return;
            }
            int indice = Math.min(totalQuadros - 1, (int) (progresso() * totalQuadros));
            contexto.save();
            contexto.setImageSmoothing(false);
            contexto.drawImage(
                    folha,
                    indice * tamanhoQuadro, 0, tamanhoQuadro, tamanhoQuadro,
                    x - tamanhoDesenho / 2, y - tamanhoDesenho / 2, tamanhoDesenho, tamanhoDesenho);
            contexto.restore();
        }
    }

    /** Exibe a sprite do caça inimigo revelado acompanhada da sprite da mira "[ ALVO TRAVADO ]". */
    private static class VultoInimigo extends Efeito {
        private final double x;
        private final double y;
        private final double angulo;
        private final double inclinacao;
        private final double propulsao;

        VultoInimigo(double x, double y, double angulo, double inclinacao, double propulsao, double duracao) {
            super(duracao);
            this.x = x;
            this.y = y;
            this.angulo = angulo;
            this.inclinacao = inclinacao;
            this.propulsao = propulsao;
        }

        @Override
        void desenhar(GraphicsContext contexto, double tempo) {
            double opacidade = 0.90 * (1 - progresso());
            ModeloNave modeloInimigo = ConfiguracoesPartida.obterInstancia().getModeloInimigo();
            DesenhoNave.desenhar(contexto, x, y, angulo, modeloInimigo, inclinacao, propulsao, tempo, opacidade, false);

            if (FOLHA_TRAVA != null && !FOLHA_TRAVA.isError()) {
                int quadro = ((int) (tempo * 10.0)) % QUADROS_TRAVA;
                contexto.save();
                contexto.setGlobalAlpha(opacidade);
                contexto.setImageSmoothing(false);
                contexto.drawImage(
                        FOLHA_TRAVA,
                        quadro * TAMANHO_QUADRO_TRAVA, 0, TAMANHO_QUADRO_TRAVA, TAMANHO_QUADRO_TRAVA,
                        x - 38, y - 42, TAMANHO_QUADRO_TRAVA, TAMANHO_QUADRO_TRAVA);
                contexto.restore();
            }
        }
    }
}
