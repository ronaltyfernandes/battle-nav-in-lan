package duelo.configuracao;

/**
 * Parâmetros da IA para cada dificuldade.
 */
public enum Dificuldade {

    //        rótulo      erro  reação tiroMin tiroMax esquiva carregado movimento economiza
    FACIL  ("Recruta",    100,  0.60,  1.10,   1.90,   0.20,   0.12,     0.70,     false),
    NORMAL ("Veterano",    55,  0.35,  0.75,   1.40,   0.50,   0.22,     0.85,     false),
    DIFICIL("Ás Aéreo",    28,  0.18,  0.45,   0.95,   0.80,   0.32,     1.00,     true);

    private final String rotulo;
    private final double erroMira;             // erro (px) ao estimar a posição do adversário
    private final double tempoReacao;          // s até a IA "processar" um tiro que viu
    private final double intervaloTiroMinimo;  // s
    private final double intervaloTiroMaximo;  // s
    private final double chanceEsquiva;        // 0..1 chance de desviar de um tiro que vem na direção dela
    private final double chanceCarregado;      // 0..1 chance de usar o disparo carregado
    private final double fatorMovimento;       // fração da velocidade máxima ao passear
    private final boolean economizaEnergia;    // evita zerar a energia

    Dificuldade(String rotulo, double erroMira, double tempoReacao, double intervaloTiroMinimo,
                double intervaloTiroMaximo, double chanceEsquiva, double chanceCarregado,
                double fatorMovimento, boolean economizaEnergia) {
        this.rotulo = rotulo;
        this.erroMira = erroMira;
        this.tempoReacao = tempoReacao;
        this.intervaloTiroMinimo = intervaloTiroMinimo;
        this.intervaloTiroMaximo = intervaloTiroMaximo;
        this.chanceEsquiva = chanceEsquiva;
        this.chanceCarregado = chanceCarregado;
        this.fatorMovimento = fatorMovimento;
        this.economizaEnergia = economizaEnergia;
    }

    public String getRotulo() { return rotulo; }
    public double getErroMira() { return erroMira; }
    public double getTempoReacao() { return tempoReacao; }
    public double getIntervaloTiroMinimo() { return intervaloTiroMinimo; }
    public double getIntervaloTiroMaximo() { return intervaloTiroMaximo; }
    public double getChanceEsquiva() { return chanceEsquiva; }
    public double getChanceCarregado() { return chanceCarregado; }
    public double getFatorMovimento() { return fatorMovimento; }
    public boolean economizaEnergia() { return economizaEnergia; }
}
