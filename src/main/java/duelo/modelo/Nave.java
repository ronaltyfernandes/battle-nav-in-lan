package duelo.modelo;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.util.MatematicaUtil;

import java.util.ArrayList;
import java.util.List;

public class Nave {

    /** Disparo emitido pela nave neste quadro, com tipo e potência (dano/vida). */
    public record Disparo(TipoDisparo tipo, int potencia) {
    }

    private static final double TAXA_ACUMULO_CARGA =
            ConfiguracaoJogo.CUSTO_CARREGADO_MAXIMO / ConfiguracaoJogo.TEMPO_CARGA_MAXIMA;
    private static final double VELOCIDADE_INCLINACAO_VISUAL = 8.5;
    private static final double VELOCIDADE_PROPULSAO_VISUAL = 10.0;

    private final Lado lado;
    private double x;
    private double y;
    private double anguloMira;

    // Intenções definidas pelo controlador a cada quadro
    private double movimentoX;
    private double movimentoY;
    private boolean gatilhoPressionado;
    private boolean gatilhoEstavaPressionado;

    // Estados
    private int vida = ConfiguracaoJogo.VIDA_MAXIMA;
    private double energia = ConfiguracaoJogo.ENERGIA_MAXIMA;
    private boolean esgotada;
    private double atrasoRecarga;
    private boolean carregando;
    private double energiaAcumulada;
    private double carga;
    private double recargaDisparo;
    private double claraoImpacto;
    private double inclinacaoVisual; // -1 (esquerda forte) .. +1 (direita forte)
    private double propulsaoVisual;  // -1 (freio/ré) .. 0 (cruzeiro) .. +1 (pós-combustor)

    // Poder especial da classe
    private ClasseNave classe = ClasseNave.INTERCEPTORA;
    private double recargaHabilidade;
    private boolean habilidadePressionada;
    private boolean habilidadeEstavaPressionada;
    private boolean habilidadeAcionada;
    private double ultimaRecargaHabilidadeNotificada;

    private double ultimaEnergiaNotificada = energia;
    private final List<ObservadorNave> observadores = new ArrayList<>();

    public Nave(Lado lado, double x, double y) {
        this.lado = lado;
        this.x = x;
        this.y = y;
        this.anguloMira = lado.getAnguloFrontal();
    }

    /** Inscreve um observador e já envia o estado atual para ele. */
    public void adicionarObservador(ObservadorNave observador) {
        observadores.add(observador);
        observador.aoMudarVida(this);
        observador.aoMudarEnergia(this);
        observador.aoMudarCarga(this);
        observador.aoMudarHabilidade(this);
    }

    public void removerObservador(ObservadorNave observador) {
        observadores.remove(observador);
    }

    private void notificarVidaAlterada() {
        for (ObservadorNave observador : List.copyOf(observadores)) {
            observador.aoMudarVida(this);
        }
    }

    private void notificarEnergiaAlterada() {
        ultimaEnergiaNotificada = energia;
        for (ObservadorNave observador : List.copyOf(observadores)) {
            observador.aoMudarEnergia(this);
        }
    }

    private void notificarCargaAlterada() {
        for (ObservadorNave observador : List.copyOf(observadores)) {
            observador.aoMudarCarga(this);
        }
    }

    private void notificarHabilidadeAlterada() {
        ultimaRecargaHabilidadeNotificada = recargaHabilidade;
        for (ObservadorNave observador : List.copyOf(observadores)) {
            observador.aoMudarHabilidade(this);
        }
    }

    private boolean recargaHabilidadeMudou() {
        return Math.abs(recargaHabilidade - ultimaRecargaHabilidadeNotificada) >= 0.1
                || (recargaHabilidade == 0 && ultimaRecargaHabilidadeNotificada != 0);
    }

    private void notificarDestruicao() {
        for (ObservadorNave observador : List.copyOf(observadores)) {
            observador.aoSerDestruida(this);
        }
    }

    // Intenções (chamadas pelo controlador)

    /** Direção desejada de movimento; cada eixo entre -1 e 1. */
    public void definirMovimento(double dx, double dy) {
        this.movimentoX = dx;
        this.movimentoY = dy;
    }

    public void definirGatilhoPressionado(boolean pressionado) {
        this.gatilhoPressionado = pressionado;
    }

    /** Botão do poder especial (a ativação ocorre ao apertar, respeitando a recarga). */
    public void definirHabilidadePressionada(boolean pressionada) {
        this.habilidadePressionada = pressionada;
    }

    public void definirClasse(ClasseNave classe) {
        if (classe != null) {
            this.classe = classe;
        }
    }

    /** true uma única vez por ativação do poder; quem executa o efeito é o Mundo. */
    public boolean consumirHabilidadeAcionada() {
        boolean acionada = habilidadeAcionada;
        habilidadeAcionada = false;
        return acionada;
    }

    /** Mira num ângulo; fica limitada ao cone voltado para o adversário. */
    public void definirAnguloMira(double angulo) {
        double frente = lado.getAnguloFrontal();
        double maximo = Math.toRadians(ConfiguracaoJogo.ANGULO_MAXIMO_MIRA_GRAUS);
        double diferenca = MatematicaUtil.limitar(MatematicaUtil.normalizarAngulo(angulo - frente), -maximo, maximo);
        this.anguloMira = frente + diferenca;
    }

    /** Mira num ponto da arena. */
    public void mirarEm(double alvoX, double alvoY) {
        definirAnguloMira(Math.atan2(alvoY - y, alvoX - x));
    }

    /** Zera as intenções sem disparar (usado no fim da partida). */
    public void pararEntradas() {
        movimentoX = 0;
        movimentoY = 0;
        gatilhoPressionado = false;
        gatilhoEstavaPressionado = false;
        habilidadePressionada = false;
        habilidadeEstavaPressionada = false;
        if (carregando) {
            carregando = false;
            energiaAcumulada = 0;
            carga = 0;
            notificarCargaAlterada();
        }
    }

    /**
     * Avança a nave no tempo.
     * @return o disparo (tipo + potência) a criar neste quadro, ou null.
     */
    public Disparo atualizar(double deltaTempo) {
        if (!estaViva()) {
            return null;
        }
        recargaDisparo = Math.max(0, recargaDisparo - deltaTempo);
        claraoImpacto = Math.max(0, claraoImpacto - deltaTempo);

        mover(deltaTempo);
        Disparo disparo = processarGatilho(deltaTempo);
        recarregar(deltaTempo);
        processarHabilidade(deltaTempo);

        if (Math.abs(energia - ultimaEnergiaNotificada) >= 0.05) {
            notificarEnergiaAlterada();
        }
        return disparo;
    }

    private void processarHabilidade(double deltaTempo) {
        recargaHabilidade = Math.max(0, recargaHabilidade - deltaTempo);
        boolean apertou = habilidadePressionada && !habilidadeEstavaPressionada;
        habilidadeEstavaPressionada = habilidadePressionada;
        if (apertou && recargaHabilidade <= 0) {
            recargaHabilidade = ConfiguracaoJogo.RECARGA_HABILIDADE;
            habilidadeAcionada = true;
            notificarHabilidadeAlterada();
        } else if (recargaHabilidadeMudou()) {
            notificarHabilidadeAlterada();
        }
    }

    private void mover(double deltaTempo) {
        double mx = movimentoX;
        double my = movimentoY;
        double comprimento = Math.hypot(mx, my);
        if (comprimento > 1) {
            mx /= comprimento;
            my /= comprimento;
        }
        x += mx * ConfiguracaoJogo.VELOCIDADE_NAVE * deltaTempo;
        y += my * ConfiguracaoJogo.VELOCIDADE_NAVE * deltaTempo;

        double raio = ConfiguracaoJogo.RAIO_NAVE;
        x = MatematicaUtil.limitar(x, raio + 6, ConfiguracaoJogo.LARGURA_ARENA - raio - 6);
        y = MatematicaUtil.limitar(y, lado.yMinimo(raio), lado.yMaximo(raio));

        atualizarPosturaVisual(mx, my, deltaTempo);
    }

    /**
     * Projeta o movimento nos eixos locais do caça (frente da mira e asa direita)
     * e interpola suavemente a inclinação das asas e o regime de propulsão.
     */
    private void atualizarPosturaVisual(double mx, double my, double deltaTempo) {
        double frenteX = Math.cos(anguloMira);
        double frenteY = Math.sin(anguloMira);
        double direitaX = -frenteY;
        double direitaY = frenteX;

        double alvoAvanco = 0;
        double alvoLateral = 0;
        if (Math.hypot(mx, my) > 1e-3) {
            alvoAvanco = MatematicaUtil.limitar((mx * frenteX + my * frenteY) / 0.65, -1, 1);
            alvoLateral = MatematicaUtil.limitar((mx * direitaX + my * direitaY) / 0.65, -1, 1);
        }

        inclinacaoVisual = aproximar(inclinacaoVisual, alvoLateral, VELOCIDADE_INCLINACAO_VISUAL * deltaTempo);
        propulsaoVisual = aproximar(propulsaoVisual, alvoAvanco, VELOCIDADE_PROPULSAO_VISUAL * deltaTempo);
    }

    private static double aproximar(double atual, double alvo, double passoMaximo) {
        if (atual < alvo) {
            return Math.min(alvo, atual + passoMaximo);
        }
        return Math.max(alvo, atual - passoMaximo);
    }

    /**
     * Toque rápido = bala normal (1 de dano).
     * Segurar = acumula energia continuamente para lançar um míssil de 2 até 8 de dano.
     */
    private Disparo processarGatilho(double deltaTempo) {
        boolean apertou = gatilhoPressionado && !gatilhoEstavaPressionado;
        boolean soltou = !gatilhoPressionado && gatilhoEstavaPressionado;
        gatilhoEstavaPressionado = gatilhoPressionado;

        if (apertou && podeAtirar()) {
            carregando = true;
            energiaAcumulada = 0;
            carga = 0;
        }

        if (carregando && gatilhoPressionado && energia >= ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO) {
            double limiteEnergia = Math.min(energia, ConfiguracaoJogo.CUSTO_CARREGADO_MAXIMO);
            double novaEnergiaAcumulada = Math.min(limiteEnergia, energiaAcumulada + TAXA_ACUMULO_CARGA * deltaTempo);
            if (novaEnergiaAcumulada != energiaAcumulada) {
                energiaAcumulada = novaEnergiaAcumulada;
                carga = energiaAcumulada / ConfiguracaoJogo.CUSTO_CARREGADO_MAXIMO;
                notificarCargaAlterada();
            }
        }

        Disparo disparo = null;
        if (soltou && carregando) {
            carregando = false;
            int potenciaMissil = calcularPotenciaCarregada(energiaAcumulada);
            double custo = 0;
            if (potenciaMissil >= ConfiguracaoJogo.DANO_CARREGADO_MINIMO) {
                disparo = new Disparo(TipoDisparo.CARREGADO, potenciaMissil);
                custo = calcularCustoParaPotencia(potenciaMissil);
            } else if (recargaDisparo <= 0 && energia >= TipoDisparo.NORMAL.getCustoEnergia()) {
                disparo = new Disparo(TipoDisparo.NORMAL, ConfiguracaoJogo.DANO_NORMAL);
                custo = TipoDisparo.NORMAL.getCustoEnergia();
            }
            energiaAcumulada = 0;
            carga = 0;
            notificarCargaAlterada();
            if (disparo != null) {
                gastarEnergia(custo);
            }
        }
        return disparo;
    }

    /** Converte a energia acumulada em potência/dano do míssil (0 se ainda for bala, ou 2..8). */
    public static int calcularPotenciaCarregada(double energiaGasta) {
        if (energiaGasta < ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO) {
            return 0;
        }
        double intervaloEnergia = ConfiguracaoJogo.CUSTO_CARREGADO_MAXIMO - ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO;
        double fracao = MatematicaUtil.limitar(
                (energiaGasta - ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO) / intervaloEnergia, 0, 1);
        int intervaloDano = ConfiguracaoJogo.DANO_CARREGADO_MAXIMO - ConfiguracaoJogo.DANO_CARREGADO_MINIMO;
        return ConfiguracaoJogo.DANO_CARREGADO_MINIMO + (int) Math.floor(fracao * intervaloDano + 1e-6);
    }

    /** Custo exato em energia para disparar um míssil com a potência informada (2..8). */
    public static double calcularCustoParaPotencia(int potencia) {
        int intervaloDano = ConfiguracaoJogo.DANO_CARREGADO_MAXIMO - ConfiguracaoJogo.DANO_CARREGADO_MINIMO;
        double fracao = MatematicaUtil.limitar(
                (double) (potencia - ConfiguracaoJogo.DANO_CARREGADO_MINIMO) / intervaloDano, 0, 1);
        return MatematicaUtil.interpolar(
                ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO,
                ConfiguracaoJogo.CUSTO_CARREGADO_MAXIMO,
                fracao);
    }

    private void gastarEnergia(double quantidade) {
        energia = Math.max(0, energia - quantidade);
        recargaDisparo = ConfiguracaoJogo.INTERVALO_DISPARO;
        atrasoRecarga = ConfiguracaoJogo.ATRASO_RECARGA;
        if (energia < TipoDisparo.NORMAL.getCustoEnergia()) {
            // Sem energia nem para uma bala normal: trava até recarregar tudo
            esgotada = true;
        }
        notificarEnergiaAlterada();
    }

    private void recarregar(double deltaTempo) {
        double maximo = ConfiguracaoJogo.ENERGIA_MAXIMA;
        if (esgotada) {
            energia = Math.min(maximo, energia + ConfiguracaoJogo.TAXA_RECARGA_ESGOTADA * deltaTempo);
            if (energia >= maximo) {
                esgotada = false;
                notificarEnergiaAlterada();
            }
        } else if (!carregando) {
            if (atrasoRecarga > 0) {
                atrasoRecarga -= deltaTempo;
            } else {
                energia = Math.min(maximo, energia + ConfiguracaoJogo.TAXA_RECARGA * deltaTempo);
            }
        }
    }

    /** Recebe o impacto de um projétil. */
    public void receberImpacto(int dano) {
        if (!estaViva()) {
            return;
        }
        vida = Math.max(0, vida - dano);
        claraoImpacto = 0.25;
        notificarVidaAlterada();
        if (vida == 0) {
            carregando = false;
            energiaAcumulada = 0;
            carga = 0;
            notificarCargaAlterada();
            notificarDestruicao();
        }
    }

    /**
     * Avança apenas a predição visual suave de movimento da nave local no Cliente LAN
     * entre snapshots recebidos do Host (sem simular disparo ou energia duplicados).
     */
    public void avancarPredicaoCliente(double deltaTempo) {
        if (!estaViva()) {
            return;
        }
        claraoImpacto = Math.max(0, claraoImpacto - deltaTempo);
        mover(deltaTempo);
    }

    /**
     * Aplica o estado autoritativo recebido pela rede na nave local do Cliente,
     * disparando os observadores de HUD e áudio quando vida, energia ou carga mudam.
     */
    public void aplicarEstadoRemoto(double novoX, double novoY, double novoAngulo, boolean sincronizarAngulo,
                                    int novaVida, double novaEnergia, boolean novaEsgotada,
                                    boolean novaCarregando, double novaEnergiaAcumulada,
                                    double novaCarga, double novoClarao, double novaRecargaHabilidade) {
        this.x = novoX;
        this.y = novoY;
        if (sincronizarAngulo) {
            this.anguloMira = novoAngulo;
        }

        int vidaAnterior = this.vida;
        if (novaVida != vidaAnterior) {
            this.vida = Math.max(0, novaVida);
            notificarVidaAlterada();
            if (this.vida == 0 && vidaAnterior > 0) {
                notificarDestruicao();
            }
        }

        boolean esgotadaMudou = this.esgotada != novaEsgotada;
        this.energia = novaEnergia;
        this.esgotada = novaEsgotada;
        if (esgotadaMudou || Math.abs(novaEnergia - ultimaEnergiaNotificada) >= 0.05) {
            notificarEnergiaAlterada();
        }

        int potenciaAnterior = this.carregando ? calcularPotenciaCarregada(this.energiaAcumulada) : 0;
        int potenciaNova = novaCarregando ? calcularPotenciaCarregada(novaEnergiaAcumulada) : 0;
        boolean cargaMudou = this.carregando != novaCarregando
                || potenciaAnterior != potenciaNova
                || Math.abs(this.carga - novaCarga) >= 0.005;
        this.carregando = novaCarregando;
        this.energiaAcumulada = novaEnergiaAcumulada;
        this.carga = novaCarga;
        if (cargaMudou) {
            notificarCargaAlterada();
        }

        this.claraoImpacto = novoClarao;

        this.recargaHabilidade = novaRecargaHabilidade;
        if (recargaHabilidadeMudou()) {
            notificarHabilidadeAlterada();
        }
    }

    /** Atualiza apenas os dados públicos do adversário no Cliente (preservando névoa de guerra). */
    public void aplicarEstadoPublicoInimigo(int novaVida, boolean revelado,
                                            double revX, double revY, double revAngulo) {
        if (revelado) {
            this.x = revX;
            this.y = revY;
            this.anguloMira = revAngulo;
        }
        int vidaAnterior = this.vida;
        if (novaVida != vidaAnterior) {
            this.vida = Math.max(0, novaVida);
            notificarVidaAlterada();
            if (this.vida == 0 && vidaAnterior > 0) {
                notificarDestruicao();
            }
        }
    }

    /** Define a última posição revelada do adversário (ao ser atingido ou destruído). */
    public void definirPosicaoRevelada(double revX, double revY, double revAngulo) {
        this.x = revX;
        this.y = revY;
        this.anguloMira = revAngulo;
    }

    public boolean estaViva() { return vida > 0; }

    /** Pode iniciar um disparo agora? */
    public boolean podeAtirar() {
        return estaViva() && !esgotada && energia >= TipoDisparo.NORMAL.getCustoEnergia();
    }

    public Lado getLado() { return lado; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getAnguloMira() { return anguloMira; }
    public double getMovimentoX() { return movimentoX; }
    public double getMovimentoY() { return movimentoY; }
    public boolean isGatilhoPressionado() { return gatilhoPressionado; }
    public int getVida() { return vida; }
    public int getVidaMaxima() { return ConfiguracaoJogo.VIDA_MAXIMA; }
    public double getEnergia() { return energia; }
    public double getEnergiaMaxima() { return ConfiguracaoJogo.ENERGIA_MAXIMA; }
    public boolean estaEsgotada() { return esgotada; }
    public boolean estaCarregando() { return carregando; }
    public double getEnergiaAcumulada() { return energiaAcumulada; }
    public double getCarga() { return carga; }
    /** Potência atual do míssil sendo carregado (0 se ainda é bala, ou 2..8). */
    public int getPotenciaCarga() { return carregando ? calcularPotenciaCarregada(energiaAcumulada) : 0; }
    public double getClaraoImpacto() { return claraoImpacto; }
    /** Inclinação visual das asas: -1 (esquerda) a +1 (direita). */
    public double getInclinacaoVisual() { return inclinacaoVisual; }
    /** Propulsão visual: +1 (pós-combustor para frente), 0 (cruzeiro), -1 (freio/reverso). */
    public double getPropulsaoVisual() { return propulsaoVisual; }
    public ClasseNave getClasse() { return classe; }
    public boolean isHabilidadePressionada() { return habilidadePressionada; }
    public double getRecargaHabilidade() { return recargaHabilidade; }
    public double getRecargaHabilidadeMaxima() { return ConfiguracaoJogo.RECARGA_HABILIDADE; }
    public boolean isHabilidadePronta() { return estaViva() && recargaHabilidade <= 0; }

    public double getBicoX() {
        return x + Math.cos(anguloMira) * ConfiguracaoJogo.DISTANCIA_BICO;
    }

    public double getBicoY() {
        return y + Math.sin(anguloMira) * ConfiguracaoJogo.DISTANCIA_BICO;
    }
}
