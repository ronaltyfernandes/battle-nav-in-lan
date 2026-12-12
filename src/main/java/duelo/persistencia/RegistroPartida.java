package duelo.persistencia;

import duelo.configuracao.Fase;
import duelo.configuracao.ModeloNave;

/**
 * Registro imutável de uma partida concluída para persistência em CSV.
 */
public final class RegistroPartida {

    private static final String SEPARADOR = ";";

    private final String dataHora;
    private final String modo;
    private final Fase fase;
    private final String adversario;
    private final ModeloNave modeloJogador;
    private final ModeloNave modeloInimigo;
    private final boolean vitoria;
    private final int duracaoSegundos;
    private final int disparosJogador;
    private final int acertosJogador;
    private final int vidaRestante;

    public RegistroPartida(String dataHora, String modo, Fase fase, String adversario,
                           ModeloNave modeloJogador, ModeloNave modeloInimigo, boolean vitoria,
                           int duracaoSegundos, int disparosJogador, int acertosJogador, int vidaRestante) {
        this.dataHora = limparTexto(dataHora, "DESCONHECIDO");
        this.modo = limparTexto(modo, "SOLO");
        this.fase = fase != null ? fase : Fase.TERRENO;
        this.adversario = limparTexto(adversario, "HOSTIL");
        this.modeloJogador = modeloJogador != null ? modeloJogador : ModeloNave.J35RP;
        this.modeloInimigo = modeloInimigo != null ? modeloInimigo : ModeloNave.J39RE;
        this.vitoria = vitoria;
        this.duracaoSegundos = Math.max(0, duracaoSegundos);
        this.disparosJogador = Math.max(0, disparosJogador);
        this.acertosJogador = Math.max(0, acertosJogador);
        this.vidaRestante = Math.max(0, vidaRestante);
    }

    public String paraLinhaCsv() {
        return String.join(SEPARADOR,
                dataHora,
                modo,
                fase.name(),
                adversario,
                modeloJogador.name(),
                modeloInimigo.name(),
                Boolean.toString(vitoria),
                Integer.toString(duracaoSegundos),
                Integer.toString(disparosJogador),
                Integer.toString(acertosJogador),
                Integer.toString(vidaRestante));
    }

    public static RegistroPartida deLinhaCsv(String linha) {
        if (linha == null || linha.isBlank()) {
            throw new IllegalArgumentException("Linha de histórico vazia.");
        }
        String[] partes = linha.split(SEPARADOR, -1);
        if (partes.length < 11) {
            throw new IllegalArgumentException("Formato de registro inválido.");
        }
        return new RegistroPartida(
                partes[0],
                partes[1],
                Fase.valueOf(partes[2].trim()),
                partes[3],
                ModeloNave.valueOf(partes[4].trim()),
                ModeloNave.valueOf(partes[5].trim()),
                Boolean.parseBoolean(partes[6].trim()),
                Integer.parseInt(partes[7].trim()),
                Integer.parseInt(partes[8].trim()),
                Integer.parseInt(partes[9].trim()),
                Integer.parseInt(partes[10].trim()));
    }

    private static String limparTexto(String valor, String padrao) {
        if (valor == null || valor.isBlank()) {
            return padrao;
        }
        return valor.replace(SEPARADOR, " ").replace("\r", "").replace("\n", "").trim();
    }

    public String getDataHora() { return dataHora; }
    public String getModo() { return modo; }
    public Fase getFase() { return fase; }
    public String getAdversario() { return adversario; }
    public ModeloNave getModeloJogador() { return modeloJogador; }
    public ModeloNave getModeloInimigo() { return modeloInimigo; }
    public boolean isVitoria() { return vitoria; }
    public int getDuracaoSegundos() { return duracaoSegundos; }
    public int getDisparosJogador() { return disparosJogador; }
    public int getAcertosJogador() { return acertosJogador; }
    public int getVidaRestante() { return vidaRestante; }
}
