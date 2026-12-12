package duelo.controle;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.Dificuldade;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.eventos.OuvinteEventoJogo;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.modelo.Projetil;
import duelo.nucleo.Mundo;
import duelo.util.MatematicaUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class ControladorIA implements ControladorNave, OuvinteEventoJogo {

    private static final double TEMPO_ANTECIPACAO_AMEACA = 0.7; // s

    private final Lado lado;
    private final Dificuldade dificuldade;
    private final Random aleatorio;

    // O que a IA sabe sobre o adversário
    private final List<double[]> avistamentosPendentes = new ArrayList<>(); // {x, y, disponivelEm}
    private double relogio;
    private boolean possuiEstimativa;
    private double estimativaX;
    private double estimativaY;
    private double idadeEstimativa;

    // Movimento
    private double alvoMovimentoX;
    private double alvoMovimentoY;
    private double tempoNovoDestino;
    private double tempoEsquiva;
    private double direcaoEsquivaX;
    private double direcaoEsquivaY;
    private final Set<Integer> ameacasAvaliadas = new HashSet<>();
    private final Set<Integer> projeteisRastreados = new HashSet<>();

    // Disparo
    private double tempoProximoDisparo;
    private double tempoSegurandoGatilho;
    private double desvioMiraX;
    private double desvioMiraY;

    public ControladorIA(Lado lado, Dificuldade dificuldade) {
        this(lado, dificuldade, new Random());
    }

    public ControladorIA(Lado lado, Dificuldade dificuldade, Random aleatorio) {
        this.lado = lado;
        this.dificuldade = dificuldade;
        this.aleatorio = aleatorio;
        this.tempoProximoDisparo = 1.0 + aleatorio.nextDouble();
        BarramentoEventos.obterInstancia().inscrever(this, TipoEventoJogo.NAVE_ATINGIDA);
    }

    @Override
    public void aoOcorrerEvento(EventoJogo evento) {
        Projetil projetil = evento.getProjetil();
        if (evento.getTipo() == TipoEventoJogo.NAVE_ATINGIDA) {
            if (evento.getNave().getLado() == lado) {
                // Fui atingido: estimo a direção de onde veio e saio daqui
                double vel = Math.hypot(projetil.getVelocidadeX(), projetil.getVelocidadeY());
                if (vel > 1e-4) {
                    double recuo = 180 + aleatorio.nextDouble() * 120;
                    registrarAvistamento(
                            projetil.getX() - (projetil.getVelocidadeX() / vel) * recuo,
                            projetil.getY() - (projetil.getVelocidadeY() / vel) * recuo,
                            dificuldade.getErroMira() * 1.3);
                }
                iniciarEsquiva(aleatorio.nextBoolean() ? 1 : -1, 0, 0.5);
            } else {
                // Acertei: sei onde o adversário estava
                registrarAvistamento(projetil.getX(), projetil.getY(), dificuldade.getErroMira() * 0.4);
            }
        }
    }

    private void registrarAvistamento(double x, double y, double ruido) {
        avistamentosPendentes.add(new double[]{
                x + aleatorio.nextGaussian() * ruido,
                y + aleatorio.nextGaussian() * ruido,
                relogio + dificuldade.getTempoReacao()
        });
    }

    // Decisão por quadro

    @Override
    public void atualizar(Nave nave, Mundo mundo, double deltaTempo) {
        relogio += deltaTempo;
        idadeEstimativa += deltaTempo;
        processarAvistamentos();
        atualizarMovimento(nave, mundo, deltaTempo);
        atualizarMiraEDisparo(nave, deltaTempo);
        atualizarHabilidade(nave, mundo);
    }

    /** Decide quando usar o poder especial da classe (flares sob ameaça, cluster com alvo estimado). */
    private void atualizarHabilidade(Nave nave, Mundo mundo) {
        boolean usar = false;
        if (nave.isHabilidadePronta() && !nave.isHabilidadePressionada()) {
            usar = switch (nave.getClasse()) {
                case INTERCEPTORA -> existeAmeacaProxima(nave, mundo)
                        && aleatorio.nextDouble() < 0.15 + 0.35 * dificuldade.getChanceEsquiva();
                case ASSALTO -> possuiEstimativa && idadeEstimativa < 2.5 && aleatorio.nextDouble() < 0.02;
            };
        }
        nave.definirHabilidadePressionada(usar);
    }

    private boolean existeAmeacaProxima(Nave nave, Mundo mundo) {
        int vidaTotal = 0;
        for (Projetil projetil : mundo.getProjeteis()) {
            if (projetil.getDono() == lado || !estaVisivelParaEsteLado(projetil)) {
                continue;
            }
            double dx = nave.getX() - projetil.getX();
            double dy = nave.getY() - projetil.getY();
            boolean aproximando = dx * projetil.getVelocidadeX() + dy * projetil.getVelocidadeY() > 0;
            if (aproximando && Math.hypot(dx, dy) <= ConfiguracaoJogo.FLARES_RAIO * 0.8) {
                vidaTotal += projetil.getVida();
            }
        }
        return vidaTotal >= 3;
    }

    private void processarAvistamentos() {
        Lado adversario = lado.adversario();
        double raio = ConfiguracaoJogo.RAIO_NAVE;
        Iterator<double[]> iterador = avistamentosPendentes.iterator();
        while (iterador.hasNext()) {
            double[] avistamento = iterador.next();
            if (avistamento[2] <= relogio) {
                estimativaX = MatematicaUtil.limitar(avistamento[0], raio, ConfiguracaoJogo.LARGURA_ARENA - raio);
                estimativaY = MatematicaUtil.limitar(avistamento[1], adversario.yMinimo(raio), adversario.yMaximo(raio));
                possuiEstimativa = true;
                idadeEstimativa = 0;
                iterador.remove();
            }
        }
    }

    private void atualizarMovimento(Nave nave, Mundo mundo, double deltaTempo) {
        tempoNovoDestino -= deltaTempo;
        double distancia = Math.hypot(alvoMovimentoX - nave.getX(), alvoMovimentoY - nave.getY());
        if (tempoNovoDestino <= 0 || distancia < 10) {
            escolherDestinoMovimento();
        }
        verificarAmeacas(nave, mundo);

        double mx;
        double my;
        if (tempoEsquiva > 0) {
            tempoEsquiva -= deltaTempo;
            mx = direcaoEsquivaX;
            my = direcaoEsquivaY;
        } else {
            double dx = alvoMovimentoX - nave.getX();
            double dy = alvoMovimentoY - nave.getY();
            double comprimento = Math.hypot(dx, dy);
            // Sem energia, a IA se mexe mais rápido para não ser achada
            double velocidade = dificuldade.getFatorMovimento() * (nave.estaEsgotada() ? 1.0 : 0.8);
            mx = comprimento > 0 ? dx / comprimento * velocidade : 0;
            my = comprimento > 0 ? dy / comprimento * velocidade : 0;
        }
        nave.definirMovimento(mx, my);
    }

    private void escolherDestinoMovimento() {
        double raio = ConfiguracaoJogo.RAIO_NAVE;
        double yMinimo = lado.yMinimo(raio) + 10;
        double yMaximo = lado.yMaximo(raio) - 10;
        alvoMovimentoX = 50 + aleatorio.nextDouble() * (ConfiguracaoJogo.LARGURA_ARENA - 100);
        alvoMovimentoY = yMinimo + aleatorio.nextDouble() * (yMaximo - yMinimo);
        tempoNovoDestino = 1.0 + aleatorio.nextDouble() * 1.8;
    }

    /** Procura tiros do adversário que vão passar perto e, às vezes, desvia. */
    private void verificarAmeacas(Nave nave, Mundo mundo) {
        List<Projetil> projeteis = mundo.getProjeteis();
        if (ameacasAvaliadas.size() > 200 || projeteisRastreados.size() > 200) {
            Set<Integer> ativos = new HashSet<>();
            for (Projetil projetil : projeteis) {
                ativos.add(projetil.getId());
            }
            ameacasAvaliadas.retainAll(ativos);
            projeteisRastreados.retainAll(ativos);
        }
        for (Projetil projetil : projeteis) {
            if (projetil.getDono() == lado || !estaVisivelParaEsteLado(projetil)) {
                continue;
            }
            if (projeteisRastreados.add(projetil.getId())) {
                // Assim como o jogador, a IA só enxerga o tiro ao cruzar a linha do meio
                double vx0 = projetil.getVelocidadeX();
                double vy0 = projetil.getVelocidadeY();
                double v0 = Math.hypot(vx0, vy0);
                if (v0 > 1e-4) {
                    double recuo = 140 + aleatorio.nextDouble() * 150;
                    registrarAvistamento(
                            projetil.getX() - (vx0 / v0) * recuo,
                            projetil.getY() - (vy0 / v0) * recuo,
                            dificuldade.getErroMira() * 1.15);
                }
            }
            if (ameacasAvaliadas.contains(projetil.getId())) {
                continue;
            }
            double vx = projetil.getVelocidadeX();
            double vy = projetil.getVelocidadeY();
            double velocidadeAoQuadrado = vx * vx + vy * vy;
            double tempo = ((nave.getX() - projetil.getX()) * vx + (nave.getY() - projetil.getY()) * vy)
                    / velocidadeAoQuadrado;
            if (tempo < 0 || tempo > TEMPO_ANTECIPACAO_AMEACA) {
                continue;
            }
            double pontoMaisProximoX = projetil.getX() + vx * tempo;
            double pontoMaisProximoY = projetil.getY() + vy * tempo;
            double distanciaMinima = Math.hypot(nave.getX() - pontoMaisProximoX, nave.getY() - pontoMaisProximoY);
            if (distanciaMinima > ConfiguracaoJogo.RAIO_NAVE + projetil.getRaio() + 12) {
                continue;
            }
            ameacasAvaliadas.add(projetil.getId());
            if (aleatorio.nextDouble() < dificuldade.getChanceEsquiva()) {
                double velocidade = Math.sqrt(velocidadeAoQuadrado);
                double normalX = -vy / velocidade;
                double normalY = vx / velocidade;
                double ladoDesvio = (nave.getX() - pontoMaisProximoX) * normalX
                        + (nave.getY() - pontoMaisProximoY) * normalY;
                double sinal = ladoDesvio == 0 ? (aleatorio.nextBoolean() ? 1 : -1) : Math.signum(ladoDesvio);
                double dx = normalX * sinal;
                double dy = normalY * sinal;
                boolean pertoEsquerda = nave.getX() < 70 && dx < 0;
                boolean pertoDireita = nave.getX() > ConfiguracaoJogo.LARGURA_ARENA - 70 && dx > 0;
                if (pertoEsquerda || pertoDireita) {
                    dx = -dx;
                    dy = -dy;
                }
                iniciarEsquiva(dx, dy, 0.35);
            }
        }
    }

    private boolean estaVisivelParaEsteLado(Projetil projetil) {
        return lado == Lado.JOGADOR
                ? projetil.getY() >= ConfiguracaoJogo.Y_LINHA_CENTRAL
                : projetil.getY() <= ConfiguracaoJogo.Y_LINHA_CENTRAL;
    }

    private void iniciarEsquiva(double dx, double dy, double duracao) {
        direcaoEsquivaX = dx;
        direcaoEsquivaY = dy;
        tempoEsquiva = duracao;
    }

    private void atualizarMiraEDisparo(Nave nave, double deltaTempo) {
        // Para onde mirar
        double alvoX;
        double alvoY;
        double dispersao;
        if (possuiEstimativa) {
            alvoX = estimativaX;
            alvoY = estimativaY;
            dispersao = dificuldade.getErroMira() * 0.5 + Math.min(idadeEstimativa, 4) * 22;
        } else {
            Lado adversario = lado.adversario();
            double raio = ConfiguracaoJogo.RAIO_NAVE;
            alvoX = ConfiguracaoJogo.LARGURA_ARENA / 2;
            alvoY = (adversario.yMinimo(raio) + adversario.yMaximo(raio)) / 2;
            dispersao = 150;
        }
        nave.mirarEm(alvoX + desvioMiraX, alvoY + desvioMiraY);

        // Segurando o gatilho (toque curto ou carga)
        if (tempoSegurandoGatilho > 0) {
            nave.definirGatilhoPressionado(true);
            tempoSegurandoGatilho -= deltaTempo;
            return;
        }
        nave.definirGatilhoPressionado(false);

        tempoProximoDisparo -= deltaTempo;
        if (tempoProximoDisparo > 0 || !nave.podeAtirar()) {
            return;
        }
        if (dificuldade.economizaEnergia() && nave.getEnergia() < 45 && idadeEstimativa > 1.0) {
            tempoProximoDisparo = 0.4; // guarda energia até ter informação nova
            return;
        }

        desvioMiraX = aleatorio.nextGaussian() * dispersao;
        desvioMiraY = aleatorio.nextGaussian() * dispersao * 0.5;

        boolean confiante = possuiEstimativa && idadeEstimativa < 1.5;
        boolean longeDaFronteira = Math.abs(nave.getY() - ConfiguracaoJogo.Y_LINHA_CENTRAL) > 150;
        double chanceCarregado = dificuldade.getChanceCarregado()
                * (confiante ? 1.5 : 0.6)
                * (longeDaFronteira ? 1.6 : 1.0);
        if (nave.getEnergia() >= ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO + 10
                && aleatorio.nextDouble() < chanceCarregado) {
            double taxaCarga = ConfiguracaoJogo.CUSTO_CARREGADO_MAXIMO / ConfiguracaoJogo.TEMPO_CARGA_MAXIMA;
            double tempoMinimo = (ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO + 4) / taxaCarga;
            double tetoDificuldade = switch (dificuldade) {
                case FACIL -> 1.15;
                case NORMAL -> 2.10;
                case DIFICIL -> ConfiguracaoJogo.TEMPO_CARGA_MAXIMA;
            };
            double tempoMaximo = Math.min(nave.getEnergia() / taxaCarga, tetoDificuldade);
            tempoSegurandoGatilho = tempoMaximo <= tempoMinimo
                    ? tempoMinimo
                    : MatematicaUtil.interpolar(tempoMinimo, tempoMaximo, aleatorio.nextDouble());
        } else {
            tempoSegurandoGatilho = 1e-6; // um toque (bala normal)
        }
        tempoProximoDisparo = MatematicaUtil.interpolar(
                dificuldade.getIntervaloTiroMinimo(), dificuldade.getIntervaloTiroMaximo(), aleatorio.nextDouble());
    }

    @Override
    public void encerrar() {
        BarramentoEventos.obterInstancia().desinscrever(this);
    }
}
