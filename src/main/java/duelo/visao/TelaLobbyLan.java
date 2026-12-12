package duelo.visao;

import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;
import duelo.audio.GerenciadorAudio;
import duelo.audio.Som;
import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.configuracao.ModeloNave;
import duelo.rede.ConexaoLan;
import duelo.rede.DescobertaLan;
import duelo.rede.DescobertaLan.SalaDescoberta;
import duelo.rede.ProtocoloLan;
import duelo.rede.ProtocoloLan.BemVindo;
import duelo.rede.ProtocoloLan.Ola;
import duelo.rede.SessaoLan;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class TelaLobbyLan {

    private final StackPane raiz;
    private final TextField campoIndicativo;
    private final TextField campoPortaHost;
    private final TextField campoIpCliente;
    private final TextField campoPortaCliente;
    private final VBox listaSalasBox;
    private final Label rotuloStatus;
    private final Button botaoHospedar;
    private final Button botaoBuscar;
    private final Button botaoConectar;
    private final ToggleButton abaHost;
    private final ToggleButton abaCliente;

    private final AtomicBoolean encerrada = new AtomicBoolean(false);
    private volatile Server servidorHost;
    private volatile boolean hospedando;
    private volatile boolean conectando;

    public TelaLobbyLan() {
        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        SessaoLan.encerrarAtual("Entrando no lobby LAN.");

        Label etiqueta = ComponentesInterface.rotulo("COMUNICAÇÃO TÁTICA - REDE LOCAL", 11, FontWeight.BOLD, "etiqueta-operacao");
        Label titulo = ComponentesInterface.rotulo("OPERAÇÃO EM LAN", 26, FontWeight.BOLD, "cabecalho-guerra");

        // Indicativo do piloto + aeronave atual
        campoIndicativo = criarCampoTexto(cfg.getNomePiloto(), "INDICATIVO", 170);
        campoIndicativo.textProperty().addListener((obs, ant, novo) -> cfg.setNomePiloto(novo));
        Label infoNave = ComponentesInterface.rotulo(
                "CAÇA: " + cfg.getModeloJogador().getNome(), 12, FontWeight.BOLD, "selo-confirmado");
        HBox barraPiloto = new HBox(10,
                ComponentesInterface.rotulo("INDICATIVO:", 11, FontWeight.BOLD, "rotulo-secao"),
                campoIndicativo,
                infoNave);
        barraPiloto.setAlignment(Pos.CENTER);

        // Abas: Criar Sala vs Entrar em Sala
        ToggleGroup grupoModo = new ToggleGroup();
        abaHost = criarBotaoAba("CRIAR SALA (HOST)", grupoModo, true);
        abaCliente = criarBotaoAba("ENTRAR EM SALA (CLIENTE)", grupoModo, false);
        HBox seletorModo = new HBox(8, abaHost, abaCliente);
        seletorModo.setAlignment(Pos.CENTER);

        // Painel Host
        String ipsLocais = String.join("  |  ", DescobertaLan.listarIpsLocais());
        HBox linhaIpLocal = ComponentesInterface.linhaInformacao("SEU IP NA REDE LOCAL", ipsLocais);
        campoPortaHost = criarCampoTexto(String.valueOf(ProtocoloLan.PORTA_TCP_PADRAO), "PORTA", 95);
        HBox linhaPortaHost = new HBox(10,
                ComponentesInterface.rotulo("PORTA TCP DA SALA:", 11, FontWeight.BOLD, "rotulo-secao"),
                campoPortaHost);
        linhaPortaHost.setAlignment(Pos.CENTER_LEFT);

        botaoHospedar = ComponentesInterface.botaoPrincipal("ABRIR SALA E AGUARDAR OPONENTE", this::alternarHospedagem);
        botaoHospedar.setMaxWidth(Double.MAX_VALUE);

        VBox painelHost = new VBox(10, linhaIpLocal, linhaPortaHost, botaoHospedar);
        painelHost.setAlignment(Pos.CENTER);

        // Painel Cliente
        listaSalasBox = new VBox(5);
        listaSalasBox.getStyleClass().add("caixa-salas-lan");
        listaSalasBox.setMinHeight(98);
        listaSalasBox.setPrefHeight(98);
        listaSalasBox.setAlignment(Pos.TOP_CENTER);
        mostrarMensagemLista("Clique em BUSCAR SALAS para escanear a rede local.");

        botaoBuscar = ComponentesInterface.botaoSecundario("BUSCAR SALAS NA LAN (UDP)", this::buscarSalasAssincrono);
        botaoBuscar.setMinHeight(32);

        campoIpCliente = criarCampoTexto("127.0.0.1", "IP DO HOST (ex.: 192.168.0.10)", 220);
        HBox.setHgrow(campoIpCliente, Priority.ALWAYS);
        campoPortaCliente = criarCampoTexto(String.valueOf(ProtocoloLan.PORTA_TCP_PADRAO), "PORTA", 86);
        campoIpCliente.setOnAction(e -> iniciarConexaoManual());
        campoPortaCliente.setOnAction(e -> iniciarConexaoManual());

        HBox linhaManual = new HBox(8,
                ComponentesInterface.rotulo("IP:", 11, FontWeight.BOLD, "rotulo-secao"),
                campoIpCliente,
                ComponentesInterface.rotulo("PORTA:", 11, FontWeight.BOLD, "rotulo-secao"),
                campoPortaCliente);
        linhaManual.setAlignment(Pos.CENTER_LEFT);

        botaoConectar = ComponentesInterface.botaoPrincipal("CONECTAR AO HOST", this::iniciarConexaoManual);
        botaoConectar.setMaxWidth(Double.MAX_VALUE);

        VBox painelCliente = new VBox(8,
                ComponentesInterface.rotulo("SALAS DETECTADAS AUTOMATICAMENTE", 11, FontWeight.BOLD, "rotulo-secao"),
                listaSalasBox,
                botaoBuscar,
                ComponentesInterface.espacador(2),
                linhaManual,
                botaoConectar);
        painelCliente.setAlignment(Pos.CENTER_LEFT);
        painelCliente.setVisible(false);
        painelCliente.setManaged(false);

        grupoModo.selectedToggleProperty().addListener((obs, ant, sel) -> {
            if (sel == null) {
                ant.setSelected(true);
                return;
            }
            GerenciadorAudio.obterInstancia().tocar(Som.SELECAO);
            boolean modoHost = sel == abaHost;
            if (!modoHost && hospedando) {
                cancelarHospedagem("Sala fechada.");
            }
            painelHost.setVisible(modoHost);
            painelHost.setManaged(modoHost);
            painelCliente.setVisible(!modoHost);
            painelCliente.setManaged(!modoHost);
            if (!modoHost) {
                definirStatus("Selecione uma sala encontrada ou digite o IP do Host.", false);
                buscarSalasAssincrono();
            } else {
                definirStatus("Pronto para abrir sala na rede local.", false);
            }
        });

        StackPane conteinerModos = new StackPane(painelHost, painelCliente);

        rotuloStatus = ComponentesInterface.rotulo("Pronto para abrir sala na rede local.", 11, FontWeight.BOLD, "subtitulo-guerra");
        rotuloStatus.setWrapText(true);

        Button botaoVoltar = ComponentesInterface.botaoSecundario("RETORNAR À BASE (MENU)",
                () -> GerenciadorTelas.obterInstancia().mostrarMenu());
        botaoVoltar.setMaxWidth(Double.MAX_VALUE);

        VBox painel = ComponentesInterface.painelGuerra(560);
        painel.getChildren().addAll(
                ComponentesInterface.faixaAlerta(496, 5),
                etiqueta,
                titulo,
                barraPiloto,
                seletorModo,
                conteinerModos,
                rotuloStatus,
                botaoVoltar);

        raiz = new StackPane(
                ComponentesInterface.fundoComando(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA),
                painel);
        raiz.getStyleClass().add("tela");
        raiz.setPrefSize(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA);
    }

    // Hospedar sala (Host)

    private void alternarHospedagem() {
        if (hospedando) {
            cancelarHospedagem("Transmissão da sala cancelada.");
            return;
        }
        int porta = lerPorta(campoPortaHost.getText());
        if (porta <= 0) {
            definirStatus("Porta TCP inválida. Use um valor entre 1024 e 65535.", true);
            return;
        }

        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        cfg.setNomePiloto(campoIndicativo.getText());
        ModeloNave modeloHost = cfg.getModeloJogador();
        String nomeHost = cfg.getNomePiloto();

        Server server = new Server(ProtocoloLan.TAMANHO_BUFFER_ESCRITA, ProtocoloLan.TAMANHO_BUFFER_OBJETO);
        ProtocoloLan.registrar(server.getKryo());
        server.start();

        boolean udpAtivo = true;
        try {
            server.bind(porta, ProtocoloLan.PORTA_UDP_DESCOBERTA);
        } catch (IOException e) {
            udpAtivo = false;
            try {
                server.bind(porta);
            } catch (IOException e2) {
                server.stop();
                definirStatus("Não foi possível abrir a porta TCP " + porta + " (já em uso ou bloqueada).", true);
                return;
            }
        }

        servidorHost = server;
        hospedando = true;

        campoPortaHost.setDisable(true);
        campoIndicativo.setDisable(true);
        abaCliente.setDisable(true);
        botaoHospedar.setText("CANCELAR SALA (AGUARDANDO...)");
        String avisoUdp = udpAtivo
                ? "Sala visível na busca automática LAN."
                : "Porta UDP em uso: conecte pelo IP manual.";
        definirStatus("AGUARDANDO ADVERSÁRIO NA PORTA " + porta + "... " + avisoUdp, false);

        AtomicBoolean clienteAceito = new AtomicBoolean(false);
        server.addListener(new Listener() {
            @Override
            public void received(Connection c, Object objeto) {
                try {
                    if (!hospedando || encerrada.get() || !(objeto instanceof Ola ola)) {
                        return;
                    }
                    if (!clienteAceito.compareAndSet(false, true)) {
                        c.close();
                        return;
                    }
                    if (ola.versao() != ProtocoloLan.VERSAO) {
                        c.sendTCP(new BemVindo(false,
                                "Versão incompatível do protocolo LAN.", nomeHost, modeloHost,
                                ConfiguracoesPartida.obterInstancia().getFase()));
                        c.close();
                        clienteAceito.set(false);
                        return;
                    }

                    c.sendTCP(new BemVindo(true, "Conexão estabelecida.", nomeHost, modeloHost,
                            ConfiguracoesPartida.obterInstancia().getFase()));
                    server.removeListener(this);
                    hospedando = false;
                    servidorHost = null;
                    ConexaoLan conexao = new ConexaoLan(server, c);

                    Platform.runLater(() -> {
                        if (encerrada.get()) {
                            conexao.desconectar("Host saiu do lobby.");
                            return;
                        }
                        SessaoLan sessao = new SessaoLan(true, conexao, ola.nomePiloto(), modeloHost, ola.modeloCliente());
                        SessaoLan.definirAtual(sessao, () -> GerenciadorTelas.obterInstancia().iniciarPartida());
                        GerenciadorTelas.obterInstancia().iniciarPartida();
                    });
                } catch (Throwable t){
                    t.printStackTrace();
                    c.close();
                }

            }
        });
    }

    private void cancelarHospedagem(String mensagemStatus) {
        hospedando = false;
        fecharRecursosLobbyHost();
        campoPortaHost.setDisable(false);
        campoIndicativo.setDisable(false);
        abaCliente.setDisable(false);
        botaoHospedar.setText("ABRIR SALA E AGUARDAR OPONENTE");
        definirStatus(mensagemStatus, false);
    }

    private void fecharRecursosLobbyHost() {
        hospedando = false;
        Server srv = servidorHost;
        servidorHost = null;
        if (srv != null) {
            srv.stop();
        }
    }

    // Buscar e conectar (Cliente)
    private void buscarSalasAssincrono() {
        if (conectando) {
            return;
        }
        botaoBuscar.setDisable(true);
        botaoBuscar.setText("ESCANEANDO REDE LOCAL...");
        mostrarMensagemLista("Procurando salas abertas na sub-rede...");

        Thread scanner = new Thread(() -> {
            List<SalaDescoberta> salas = DescobertaLan.buscarSalas(550);
            Platform.runLater(() -> {
                if (encerrada.get()) {
                    return;
                }
                botaoBuscar.setDisable(false);
                botaoBuscar.setText("BUSCAR SALAS NA LAN (UDP)");
                atualizarListaSalas(salas);
            });
        }, "duelo-lan-scanner-udp");
        scanner.setDaemon(true);
        scanner.start();
    }

    private void atualizarListaSalas(List<SalaDescoberta> salas) {
        listaSalasBox.getChildren().clear();
        if (salas.isEmpty()) {
            mostrarMensagemLista("Nenhuma sala detectada via UDP. Tente novamente ou conecte pelo IP abaixo.");
            return;
        }
        int limite = Math.min(3, salas.size());
        for (int i = 0; i < limite; i++) {
            SalaDescoberta sala = salas.get(i);
            String rotulo = String.format("SALA LAN  -  %s:%d", sala.ip(), sala.portaTcp());
            Button item = new Button(rotulo);
            item.setFont(ComponentesInterface.fonteMono(11, FontWeight.BOLD));
            item.getStyleClass().add("botao-sala-lan");
            item.setMaxWidth(Double.MAX_VALUE);
            item.setOnAction(e -> {
                GerenciadorAudio.obterInstancia().tocar(Som.CLIQUE);
                campoIpCliente.setText(sala.ip());
                campoPortaCliente.setText(String.valueOf(sala.portaTcp()));
                conectarAoHost(sala.ip(), sala.portaTcp());
            });
            listaSalasBox.getChildren().add(item);
        }
    }

    private void mostrarMensagemLista(String texto) {
        listaSalasBox.getChildren().setAll(
                ComponentesInterface.rotulo(texto, 11, FontWeight.NORMAL, "dica-guerra"));
    }

    private void iniciarConexaoManual() {
        if (conectando) {
            return;
        }
        String ip = campoIpCliente.getText() == null ? "" : campoIpCliente.getText().trim();
        int porta = lerPorta(campoPortaCliente.getText());
        if (ip.isEmpty()) {
            definirStatus("Informe o endereço IP do Host.", true);
            return;
        }
        if (porta <= 0) {
            definirStatus("Porta TCP inválida.", true);
            return;
        }
        conectarAoHost(ip, porta);
    }

    private void conectarAoHost(String ip, int porta) {
        if (conectando) {
            return;
        }
        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        cfg.setNomePiloto(campoIndicativo.getText());
        String nomeCliente = cfg.getNomePiloto();
        ModeloNave modeloCliente = cfg.getModeloJogador();

        conectando = true;
        definirControlesClienteDesabilitados(true);
        definirStatus("CONECTANDO A " + ip + ":" + porta + "...", false);

        Thread conector = new Thread(() -> {
            Client client = new Client(ProtocoloLan.TAMANHO_BUFFER_ESCRITA, ProtocoloLan.TAMANHO_BUFFER_OBJETO);
            ProtocoloLan.registrar(client.getKryo());
            CompletableFuture<BemVindo> futuroResposta = new CompletableFuture<>();
            Listener listenerHandshake = new Listener() {
                @Override
                public void received(Connection c, Object objeto) {
                    if (objeto instanceof BemVindo bv) {
                        futuroResposta.complete(bv);
                    }
                }

                @Override
                public void disconnected(Connection c) {
                    System.out.println("[HOST] desconectou: " + c);
                    //futuroResposta.completeExceptionally(new IOException("Desconectado durante o handshake."));
                }
            };
            client.addListener(listenerHandshake);
            client.start();

            try {
                try {
                    // Host com UDP ligado: o cliente precisa registrar o UDP também
                    client.connect(ProtocoloLan.TIMEOUT_CONEXAO_MS, ip, porta, ProtocoloLan.PORTA_UDP_DESCOBERTA);
                } catch (IOException e) {
                    // Host que caiu no fallback "só TCP" (porta UDP ocupada)
                    client.connect(ProtocoloLan.TIMEOUT_CONEXAO_MS, ip, porta);
                }
                client.sendTCP(new Ola(ProtocoloLan.VERSAO, nomeCliente, modeloCliente));
                client.sendTCP(new Ola(ProtocoloLan.VERSAO, nomeCliente, modeloCliente));

                BemVindo bv = futuroResposta.get(ProtocoloLan.TIMEOUT_CONEXAO_MS, TimeUnit.MILLISECONDS);
                client.removeListener(listenerHandshake);
                if (!bv.aceito()) {
                    client.stop();
                    falharConexaoCliente("Recusado pelo Host: " + bv.mensagem());
                    return;
                }

                ConexaoLan conexao = new ConexaoLan(client);
                Platform.runLater(() -> {
                    if (encerrada.get()) {
                        conexao.desconectar("Cliente saiu do lobby.");
                        return;
                    }
                    ConfiguracoesPartida.obterInstancia().aplicarDaRede(modeloCliente, bv.modeloHost(), bv.fase());
                    SessaoLan sessao = new SessaoLan(false, conexao, bv.nomeHost(), modeloCliente, bv.modeloHost());
                    SessaoLan.definirAtual(sessao, () -> GerenciadorTelas.obterInstancia().iniciarPartida());
                    GerenciadorTelas.obterInstancia().iniciarPartida();
                });
            }  catch (Exception e) {
                e.printStackTrace();
                client.stop();
                falharConexaoCliente("Falha ao conectar em " + ip + ":" + porta
                        + " (" + e.getClass().getSimpleName() + ": " + e.getMessage() + ")");
            }
        }, "duelo-lan-conector-cliente");
        conector.setDaemon(true);
        conector.start();
    }

    private void falharConexaoCliente(String erro) {
        Platform.runLater(() -> {
            conectando = false;
            if (!encerrada.get()) {
                definirControlesClienteDesabilitados(false);
                definirStatus(erro, true);
            }
        });
    }

    private void definirControlesClienteDesabilitados(boolean desabilitado) {
        abaHost.setDisable(desabilitado);
        campoIndicativo.setDisable(desabilitado);
        campoIpCliente.setDisable(desabilitado);
        campoPortaCliente.setDisable(desabilitado);
        botaoConectar.setDisable(desabilitado);
        botaoBuscar.setDisable(desabilitado);
        listaSalasBox.setDisable(desabilitado);
    }

    // Utilitários e limpeza
    private void definirStatus(String texto, boolean erro) {
        rotuloStatus.setText(texto);
        rotuloStatus.getStyleClass().removeAll("subtitulo-guerra", "subtitulo-derrota");
        rotuloStatus.getStyleClass().add(erro ? "subtitulo-derrota" : "subtitulo-guerra");
    }

    private static ToggleButton criarBotaoAba(String texto, ToggleGroup grupo, boolean selecionado) {
        ToggleButton botao = new ToggleButton(texto);
        botao.setFont(ComponentesInterface.fonteMono(12, FontWeight.BOLD));
        botao.getStyleClass().add("botao-opcao");
        botao.setToggleGroup(grupo);
        botao.setSelected(selecionado);
        botao.setPrefWidth(240);
        return botao;
    }

    private static TextField criarCampoTexto(String valorInicial, String dica, double larguraPref) {
        TextField campo = new TextField(valorInicial);
        campo.setPromptText(dica);
        campo.setFont(ComponentesInterface.fonteMono(12, FontWeight.BOLD));
        campo.getStyleClass().add("campo-guerra");
        campo.setPrefWidth(larguraPref);
        return campo;
    }

    private static int lerPorta(String texto) {
        if (texto == null) {
            return -1;
        }
        try {
            int porta = Integer.parseInt(texto.trim());
            return (porta >= 1024 && porta <= 65535) ? porta : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public void encerrar() {
        encerrada.set(true);
        fecharRecursosLobbyHost();
    }

    public Parent getRaiz() {
        return raiz;
    }
}
