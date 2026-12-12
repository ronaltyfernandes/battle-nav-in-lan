package duelo.rede;

import com.esotericsoftware.kryo.Kryo;
import duelo.configuracao.Fase;
import duelo.configuracao.ModeloNave;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.Lado;
import duelo.modelo.TipoDisparo;

import java.util.ArrayList;
import java.util.List;

/**
 * Mensagens trocadas via KryoNet nas partidas 1v1 em rede local (LAN).
 */
public final class ProtocoloLan {

    public static final int VERSAO = 3;
    public static final int PORTA_TCP_PADRAO = 45454;
    public static final int PORTA_UDP_DESCOBERTA = 45455;
    public static final int TIMEOUT_CONEXAO_MS = 3500;
    public static final int TIMEOUT_INATIVIDADE_MS = 6000;
    public static final int KEEPALIVE_MS = 1500;
    public static final int TAMANHO_BUFFER_ESCRITA = 32768;
    public static final int TAMANHO_BUFFER_OBJETO = 8192;

    private ProtocoloLan() {
    }

    /** Registra todas as classes e enums do protocolo no Kryo de um Server ou Client. */
    public static void registrar(Kryo kryo) {
        kryo.register(ArrayList.class);
        kryo.register(Fase.class);
        kryo.register(ModeloNave.class);
        kryo.register(Lado.class);
        kryo.register(TipoDisparo.class);
        kryo.register(TipoEventoJogo.class);

        kryo.register(Ola.class);
        kryo.register(BemVindo.class);
        kryo.register(IniciarPartida.class);
        kryo.register(InputJogador.class);
        kryo.register(EstadoProjetil.class);
        kryo.register(SnapshotMundo.class);
        kryo.register(EventoRemoto.class);
        kryo.register(PausaRemota.class);
        kryo.register(PedidoRevanche.class);
        kryo.register(Desconectar.class);
    }

    public interface MensagemLan {
        default boolean ehCritica() {
            return !(this instanceof InputJogador) && !(this instanceof SnapshotMundo);
        }
    }

    /** Handshake inicial enviado pelo Cliente ao conectar no Host. */
    public static final class Ola implements MensagemLan {
        private int versao;
        private String nomePiloto;
        private ModeloNave modeloCliente;

        public Ola() {
        }

        public Ola(int versao, String nomePiloto, ModeloNave modeloCliente) {
            this.versao = versao;
            this.nomePiloto = nomePiloto;
            this.modeloCliente = modeloCliente;
        }

        public int versao() { return versao; }
        public String nomePiloto() { return nomePiloto; }
        public ModeloNave modeloCliente() { return modeloCliente; }
    }

    /** Resposta do Host ao handshake do Cliente. */
    public static final class BemVindo implements MensagemLan {
        private boolean aceito;
        private String mensagem;
        private String nomeHost;
        private ModeloNave modeloHost;
        private Fase fase;

        public BemVindo() {
        }

        public BemVindo(boolean aceito, String mensagem, String nomeHost, ModeloNave modeloHost, Fase fase) {
            this.aceito = aceito;
            this.mensagem = mensagem;
            this.nomeHost = nomeHost;
            this.modeloHost = modeloHost;
            this.fase = fase;
        }

        public boolean aceito() { return aceito; }
        public String mensagem() { return mensagem; }
        public String nomeHost() { return nomeHost; }
        public ModeloNave modeloHost() { return modeloHost; }
        public Fase fase() { return fase; }
    }

    /** Ordem do Host para iniciar (ou reiniciar em revanche) a partida. */
    public static final class IniciarPartida implements MensagemLan {
        private ModeloNave modeloJogadorLocal;
        private ModeloNave modeloAdversario;
        private Fase fase;

        public IniciarPartida() {
        }

        public IniciarPartida(ModeloNave modeloJogadorLocal, ModeloNave modeloAdversario, Fase fase) {
            this.modeloJogadorLocal = modeloJogadorLocal;
            this.modeloAdversario = modeloAdversario;
            this.fase = fase;
        }

        public ModeloNave modeloJogadorLocal() { return modeloJogadorLocal; }
        public ModeloNave modeloAdversario() { return modeloAdversario; }
        public Fase fase() { return fase; }
    }

    /** Intenções de controle do Cliente em coordenadas locais do próprio Cliente. */
    public static final class InputJogador implements MensagemLan {
        private double movimentoX;
        private double movimentoY;
        private double anguloMira;
        private boolean gatilhoPressionado;
        private boolean habilidadePressionada;

        public InputJogador() {
        }

        public InputJogador(double movimentoX, double movimentoY, double anguloMira,
                            boolean gatilhoPressionado, boolean habilidadePressionada) {
            this.movimentoX = movimentoX;
            this.movimentoY = movimentoY;
            this.anguloMira = anguloMira;
            this.gatilhoPressionado = gatilhoPressionado;
            this.habilidadePressionada = habilidadePressionada;
        }

        public double movimentoX() { return movimentoX; }
        public double movimentoY() { return movimentoY; }
        public double anguloMira() { return anguloMira; }
        public boolean gatilhoPressionado() { return gatilhoPressionado; }
        public boolean habilidadePressionada() { return habilidadePressionada; }
    }

    /** Dados resumidos de um projétil ativo já convertidos para a perspectiva do Cliente. */
    public static final class EstadoProjetil {
        private int id;
        private Lado dono;
        private TipoDisparo tipo;
        private int vidaInicial;
        private int vida;
        private double origemX;
        private double origemY;
        private double x;
        private double y;
        private double velocidadeX;
        private double velocidadeY;

        public EstadoProjetil() {
        }

        public EstadoProjetil(int id, Lado dono, TipoDisparo tipo, int vidaInicial, int vida,
                              double origemX, double origemY, double x, double y,
                              double velocidadeX, double velocidadeY) {
            this.id = id;
            this.dono = dono;
            this.tipo = tipo;
            this.vidaInicial = vidaInicial;
            this.vida = vida;
            this.origemX = origemX;
            this.origemY = origemY;
            this.x = x;
            this.y = y;
            this.velocidadeX = velocidadeX;
            this.velocidadeY = velocidadeY;
        }

        public int id() { return id; }
        public Lado dono() { return dono; }
        public TipoDisparo tipo() { return tipo; }
        public int vidaInicial() { return vidaInicial; }
        public int vida() { return vida; }
        public double origemX() { return origemX; }
        public double origemY() { return origemY; }
        public double x() { return x; }
        public double y() { return y; }
        public double velocidadeX() { return velocidadeX; }
        public double velocidadeY() { return velocidadeY; }
    }

    /**
     * Snapshot autoritativo enviado pelo Host já espelhado para a perspectiva do Cliente.
     */
    public static final class SnapshotMundo implements MensagemLan {
        private double tempoDecorrido;
        private double jogadorX;
        private double jogadorY;
        private double jogadorAngulo;
        private int jogadorVida;
        private double jogadorEnergia;
        private boolean jogadorEsgotada;
        private boolean jogadorCarregando;
        private double jogadorEnergiaAcumulada;
        private double jogadorCarga;
        private double jogadorClaraoImpacto;
        private double jogadorRecargaHabilidade;
        private int inimigoVida;
        private boolean inimigoRevelado;
        private double inimigoX;
        private double inimigoY;
        private double inimigoAngulo;
        private Lado vencedor;
        private boolean finalizado;
        private ArrayList<EstadoProjetil> projeteis;

        public SnapshotMundo() {
        }

        public SnapshotMundo(
                double tempoDecorrido,
                double jogadorX, double jogadorY, double jogadorAngulo,
                int jogadorVida, double jogadorEnergia, boolean jogadorEsgotada,
                boolean jogadorCarregando, double jogadorEnergiaAcumulada, double jogadorCarga,
                double jogadorClaraoImpacto, double jogadorRecargaHabilidade,
                int inimigoVida, boolean inimigoRevelado,
                double inimigoX, double inimigoY, double inimigoAngulo,
                Lado vencedor, boolean finalizado,
                List<EstadoProjetil> projeteis) {
            this.tempoDecorrido = tempoDecorrido;
            this.jogadorX = jogadorX;
            this.jogadorY = jogadorY;
            this.jogadorAngulo = jogadorAngulo;
            this.jogadorVida = jogadorVida;
            this.jogadorEnergia = jogadorEnergia;
            this.jogadorEsgotada = jogadorEsgotada;
            this.jogadorCarregando = jogadorCarregando;
            this.jogadorEnergiaAcumulada = jogadorEnergiaAcumulada;
            this.jogadorCarga = jogadorCarga;
            this.jogadorClaraoImpacto = jogadorClaraoImpacto;
            this.jogadorRecargaHabilidade = jogadorRecargaHabilidade;
            this.inimigoVida = inimigoVida;
            this.inimigoRevelado = inimigoRevelado;
            this.inimigoX = inimigoX;
            this.inimigoY = inimigoY;
            this.inimigoAngulo = inimigoAngulo;
            this.vencedor = vencedor;
            this.finalizado = finalizado;
            this.projeteis = projeteis instanceof ArrayList<EstadoProjetil> lista
                    ? lista
                    : new ArrayList<>(projeteis);
        }

        public double tempoDecorrido() { return tempoDecorrido; }
        public double jogadorX() { return jogadorX; }
        public double jogadorY() { return jogadorY; }
        public double jogadorAngulo() { return jogadorAngulo; }
        public int jogadorVida() { return jogadorVida; }
        public double jogadorEnergia() { return jogadorEnergia; }
        public boolean jogadorEsgotada() { return jogadorEsgotada; }
        public boolean jogadorCarregando() { return jogadorCarregando; }
        public double jogadorEnergiaAcumulada() { return jogadorEnergiaAcumulada; }
        public double jogadorCarga() { return jogadorCarga; }
        public double jogadorClaraoImpacto() { return jogadorClaraoImpacto; }
        public double jogadorRecargaHabilidade() { return jogadorRecargaHabilidade; }
        public int inimigoVida() { return inimigoVida; }
        public boolean inimigoRevelado() { return inimigoRevelado; }
        public double inimigoX() { return inimigoX; }
        public double inimigoY() { return inimigoY; }
        public double inimigoAngulo() { return inimigoAngulo; }
        public Lado vencedor() { return vencedor; }
        public boolean finalizado() { return finalizado; }
        public List<EstadoProjetil> projeteis() { return projeteis != null ? projeteis : List.of(); }
    }

    /** Evento discreto espelhado para acionar som, efeitos e fim de jogo no Cliente. */
    public static final class EventoRemoto implements MensagemLan {
        private TipoEventoJogo tipo;
        private Lado ladoAlvoOuVencedor;
        private Lado donoProjetil;
        private TipoDisparo tipoDisparo;
        private int idProjetil;
        private int potenciaProjetil;
        private double x;
        private double y;
        private double naveX;
        private double naveY;
        private double naveAngulo;
        private double duracaoPartida;
        private int disparosJogador;
        private int carregadosJogador;
        private int acertosJogador;
        private int disparosInimigo;
        private int carregadosInimigo;
        private int acertosInimigo;
        private int vidaFinalJogador;
        private int vidaFinalInimigo;

        public EventoRemoto() {
        }

        public EventoRemoto(
                TipoEventoJogo tipo,
                Lado ladoAlvoOuVencedor,
                Lado donoProjetil,
                TipoDisparo tipoDisparo,
                int idProjetil,
                int potenciaProjetil,
                double x, double y,
                double naveX, double naveY, double naveAngulo,
                double duracaoPartida,
                int disparosJogador, int carregadosJogador, int acertosJogador,
                int disparosInimigo, int carregadosInimigo, int acertosInimigo,
                int vidaFinalJogador, int vidaFinalInimigo) {
            this.tipo = tipo;
            this.ladoAlvoOuVencedor = ladoAlvoOuVencedor;
            this.donoProjetil = donoProjetil;
            this.tipoDisparo = tipoDisparo;
            this.idProjetil = idProjetil;
            this.potenciaProjetil = potenciaProjetil;
            this.x = x;
            this.y = y;
            this.naveX = naveX;
            this.naveY = naveY;
            this.naveAngulo = naveAngulo;
            this.duracaoPartida = duracaoPartida;
            this.disparosJogador = disparosJogador;
            this.carregadosJogador = carregadosJogador;
            this.acertosJogador = acertosJogador;
            this.disparosInimigo = disparosInimigo;
            this.carregadosInimigo = carregadosInimigo;
            this.acertosInimigo = acertosInimigo;
            this.vidaFinalJogador = vidaFinalJogador;
            this.vidaFinalInimigo = vidaFinalInimigo;
        }

        public TipoEventoJogo tipo() { return tipo; }
        public Lado ladoAlvoOuVencedor() { return ladoAlvoOuVencedor; }
        public Lado donoProjetil() { return donoProjetil; }
        public TipoDisparo tipoDisparo() { return tipoDisparo; }
        public int idProjetil() { return idProjetil; }
        public int potenciaProjetil() { return potenciaProjetil; }
        public double x() { return x; }
        public double y() { return y; }
        public double naveX() { return naveX; }
        public double naveY() { return naveY; }
        public double naveAngulo() { return naveAngulo; }
        public double duracaoPartida() { return duracaoPartida; }
        public int disparosJogador() { return disparosJogador; }
        public int carregadosJogador() { return carregadosJogador; }
        public int acertosJogador() { return acertosJogador; }
        public int disparosInimigo() { return disparosInimigo; }
        public int carregadosInimigo() { return carregadosInimigo; }
        public int acertosInimigo() { return acertosInimigo; }
        public int vidaFinalJogador() { return vidaFinalJogador; }
        public int vidaFinalInimigo() { return vidaFinalInimigo; }
    }

    /** Pausa ou retomada sincronizada entre os dois jogadores. */
    public static final class PausaRemota implements MensagemLan {
        private boolean pausado;

        public PausaRemota() {
        }

        public PausaRemota(boolean pausado) {
            this.pausado = pausado;
        }

        public boolean pausado() { return pausado; }
    }

    /** Sinaliza que o jogador clicou em revanche na tela final. */
    public static final class PedidoRevanche implements MensagemLan {
        public PedidoRevanche() {
        }
    }

    /** Encerramento voluntário da sessão. */
    public static final class Desconectar implements MensagemLan {
        private String motivo;

        public Desconectar() {
        }

        public Desconectar(String motivo) {
            this.motivo = motivo;
        }

        public String motivo() { return motivo; }
    }
}
