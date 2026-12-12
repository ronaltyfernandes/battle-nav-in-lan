package duelo.modelo;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.util.MatematicaUtil;

/**
 * Projétil em voo (bala ou míssil carregado).
 * Cada projétil possui uma "vida" que define tanto quanto dano ele causa na nave
 * quanto quantos impactos de projéteis adversários ele suporta antes de sumir.
 * Quanto maior a vida do míssil, maior a sua área de colisão e o seu tamanho visual.
 */
public class Projetil {

    public static final int TAMANHO_RASTRO = 9;
    private static final double ESPACAMENTO_RASTRO = 14;
    private static int proximoId = 1;

    private final int id;
    private final Lado dono;
    private final TipoDisparo tipo;
    private final int vidaInicial;
    private final double origemX;
    private final double origemY;
    private final double velocidadeX;
    private final double velocidadeY;
    private double x;
    private double y;
    private int vida;
    private double distanciaPercorrida;

    private final double[] rastroX = new double[TAMANHO_RASTRO];
    private final double[] rastroY = new double[TAMANHO_RASTRO];
    private int quantidadeRastro;
    private int cabecaRastro;
    private double distanciaDesdeRastro;

    public Projetil(Lado dono, TipoDisparo tipo, int potencia, double x, double y, double angulo) {
        this.id = proximoId++;
        this.dono = dono;
        this.tipo = tipo;
        this.vidaInicial = Math.max(1, potencia);
        this.vida = this.vidaInicial;
        this.x = x;
        this.y = y;
        this.origemX = x;
        this.origemY = y;
        this.velocidadeX = Math.cos(angulo) * tipo.getVelocidade();
        this.velocidadeY = Math.sin(angulo) * tipo.getVelocidade();
        adicionarPontoRastro(x, y);
    }

    /** Constrói um projétil espelhado no Cliente LAN preservando o ID autoritativo e o rastro inicial. */
    public Projetil(int id, Lado dono, TipoDisparo tipo, int vidaInicial, int vida,
                    double origemX, double origemY, double x, double y,
                    double velocidadeX, double velocidadeY) {
        this.id = id;
        this.dono = dono;
        this.tipo = tipo;
        this.vidaInicial = Math.max(1, vidaInicial);
        this.vida = Math.max(0, vida);
        this.origemX = origemX;
        this.origemY = origemY;
        this.x = x;
        this.y = y;
        this.velocidadeX = velocidadeX;
        this.velocidadeY = velocidadeY;

        double dx = x - origemX;
        double dy = y - origemY;
        double distTotal = Math.hypot(dx, dy);
        this.distanciaPercorrida = distTotal;
        if (distTotal < 1e-4) {
            adicionarPontoRastro(x, y);
        } else {
            double ux = dx / distTotal;
            double uy = dy / distTotal;
            int passos = Math.min(TAMANHO_RASTRO - 1, (int) (distTotal / ESPACAMENTO_RASTRO));
            for (int i = passos; i >= 0; i--) {
                double recuo = i * ESPACAMENTO_RASTRO;
                adicionarPontoRastro(x - ux * recuo, y - uy * recuo);
            }
        }
    }

    /** Sincroniza posição e vida restante de um projétil já rastreado no Cliente LAN. */
    public void sincronizarRemoto(double novoX, double novoY, int novaVida) {
        this.x = novoX;
        this.y = novoY;
        this.vida = Math.max(0, novaVida);
    }

    /** Calcula o raio de colisão de um míssil para uma determinada vida/potência (1..8). */
    public static double calcularRaioCarregado(int potencia) {
        if (potencia <= 1) {
            return ConfiguracaoJogo.RAIO_CARREGADO_BASE;
        }
        double fator = MatematicaUtil.limitar(
                (double) (potencia - ConfiguracaoJogo.DANO_CARREGADO_MINIMO)
                        / (ConfiguracaoJogo.DANO_CARREGADO_MAXIMO - ConfiguracaoJogo.DANO_CARREGADO_MINIMO),
                0, 1);
        return MatematicaUtil.interpolar(
                ConfiguracaoJogo.RAIO_CARREGADO_MINIMO,
                ConfiguracaoJogo.RAIO_CARREGADO_MAXIMO,
                fator);
    }

    public void atualizar(double deltaTempo) {
        x += velocidadeX * deltaTempo;
        y += velocidadeY * deltaTempo;

        // Marca pontos do rastro em intervalos fixos de distância
        double velocidade = tipo.getVelocidade();
        double passo = velocidade * deltaTempo;
        distanciaPercorrida += passo;
        double direcaoX = velocidadeX / velocidade;
        double direcaoY = velocidadeY / velocidade;
        distanciaDesdeRastro += passo;
        while (distanciaDesdeRastro >= ESPACAMENTO_RASTRO) {
            distanciaDesdeRastro -= ESPACAMENTO_RASTRO;
            adicionarPontoRastro(x - direcaoX * distanciaDesdeRastro, y - direcaoY * distanciaDesdeRastro);
        }
    }

    private void adicionarPontoRastro(double px, double py) {
        rastroX[cabecaRastro] = px;
        rastroY[cabecaRastro] = py;
        cabecaRastro = (cabecaRastro + 1) % TAMANHO_RASTRO;
        quantidadeRastro = Math.min(quantidadeRastro + 1, TAMANHO_RASTRO);
    }

    /** Ponto do rastro: índice 0 = mais recente. */
    public double getRastroX(int indice) {
        return rastroX[(cabecaRastro - 1 - indice + TAMANHO_RASTRO * 2) % TAMANHO_RASTRO];
    }

    public double getRastroY(int indice) {
        return rastroY[(cabecaRastro - 1 - indice + TAMANHO_RASTRO * 2) % TAMANHO_RASTRO];
    }

    public int getQuantidadeRastro() {
        return quantidadeRastro;
    }

    public boolean estaForaDaArena() {
        double raio = getRaio();
        return x < -raio || x > ConfiguracaoJogo.LARGURA_ARENA + raio
                || y < -raio || y > ConfiguracaoJogo.ALTURA_ARENA + raio;
    }

    /** Balas menores (normais) desaparecem após percorrer 60% do mapa. */
    public boolean atingiuAlcanceMaximo() {
        return tipo == TipoDisparo.NORMAL && distanciaPercorrida >= ConfiguracaoJogo.ALCANCE_MAXIMO_NORMAL;
    }

    public boolean colideCom(double centroX, double centroY, double raioAlvo) {
        double dx = centroX - x;
        double dy = centroY - y;
        double velocidade = Math.hypot(velocidadeX, velocidadeY);
        if (tipo != TipoDisparo.CARREGADO || velocidade < 1e-6) {
            double somaRaios = raioAlvo + getRaio();
            return dx * dx + dy * dy <= somaRaios * somaRaios;
        }
        // Míssil grande: hitbox elíptica, mais larga no sentido perpendicular ao voo
        double ux = velocidadeX / velocidade;
        double uy = velocidadeY / velocidade;
        double ao = dx * ux + dy * uy;
        double perp = -dx * uy + dy * ux;
        double semiLongo = getRaio() + raioAlvo;
        double semiLargo = getRaio() * ConfiguracaoJogo.FATOR_LARGURA_HITBOX_CARREGADO + raioAlvo;
        return (ao * ao) / (semiLongo * semiLongo) + (perp * perp) / (semiLargo * semiLargo) <= 1;
    }

    public boolean colideCom(Projetil outro) {
        return colideCom(outro.x, outro.y, outro.getRaio())
                || outro.colideCom(x, y, getRaio());
    }

    /** Reduz a vida (e consequentemente o dano e tamanho) deste projétil ao colidir com outro. */
    public void receberDano(int dano) {
        vida = Math.max(0, vida - dano);
    }

    public void destruir() {
        vida = 0;
    }

    public int getId() { return id; }
    public Lado getDono() { return dono; }
    public TipoDisparo getTipo() { return tipo; }
    public int getVida() { return vida; }
    public int getVidaInicial() { return vidaInicial; }
    /** O dano causado por este projétil acompanha sua vida restante. */
    public int getDano() { return vida; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getVelocidadeX() { return velocidadeX; }
    public double getVelocidadeY() { return velocidadeY; }
    public double getOrigemX() { return origemX; }
    public double getOrigemY() { return origemY; }
    public double getRaio() {
        return switch (tipo) {
            case CARREGADO -> calcularRaioCarregado(vida);
            case CLUSTER -> ConfiguracaoJogo.RAIO_CLUSTER;
            default -> ConfiguracaoJogo.RAIO_NORMAL;
        };
    }
    public boolean estaAtivo() { return vida > 0; }
}
