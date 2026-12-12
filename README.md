# Duelo Oculto - Operação Aérea

Jogo de combate aéreo tático por radar desenvolvido em **Java 17 + JavaFX 21 + Maven**, com modo solo contra IA e multiplayer 1v1 em rede local (LAN) usando **KryoNet**.

## Screenshots

| Combate na Arena | Lobby LAN | Tela de Fim de Jogo |
|---|---|---|
| ![Gameplay](screenShots/gameplay-POO.PNG) | ![Lobby LAN](screenShots/tela-lan-POO.PNG) | ![Tela Abatido](screenShots/tela%20abatido.PNG) |

## Requisitos

- **JDK 17 ou superior**
- **Maven** (ou suporte Maven integrado do IntelliJ IDEA)

## Como executar

### Pelo IntelliJ IDEA

1. Abra a pasta do projeto no IntelliJ IDEA.
2. Se o projeto ainda não estiver importado como Maven, clique com o botão direito em `pom.xml` e selecione **Add as Maven Project**.
3. Aguarde o download das dependências do JavaFX e do KryoNet.
4. Execute a classe `duelo.Inicializador` (ou utilize a configuração **Duelo Oculto - Operacao Aerea (Inicializador)** no topo da IDE).

> Execute `duelo.Inicializador` em vez de `duelo.Aplicacao` diretamente pela IDE para evitar erro de carregamento dos módulos do JavaFX. Em JDK 24 ou superior, mantenha o argumento `--enable-native-access=ALL-UNNAMED` nas opções da VM.

Também é possível rodar pela aba **Maven** do IntelliJ em `Plugins > javafx > javafx:run`.

### Pelo terminal com Maven

```bash
mvn javafx:run
```

### Executando ou gerando o `.jar`

O fat JAR pronto para execução já está na raiz do repositório (`duelo-oculto-lan-1.0.jar`, ao lado da pasta `dados/`):

```bash
java --enable-native-access=ALL-UNNAMED -jar duelo-oculto-lan-1.0.jar
```

Para recompilar e empacotar novamente:

```bash
mvn clean package
java --enable-native-access=ALL-UNNAMED -jar target/duelo-oculto-lan-1.0.jar
```

*(Em JDK 17 a 23 o parâmetro `--enable-native-access=ALL-UNNAMED` não é necessário.)*

## Controles e mecânicas

| Comando | Ação |
|---|---|
| W A S D / Setas | pilotar o caça no espaço aéreo aliado |
| Mouse / Q / E | mirar |
| Clique esquerdo / Espaço | disparo rápido (1 de dano e vida) |
| Segurar até 3,2 s e soltar | míssil carregado (2 a 8 de dano e vida) |
| Shift / Clique direito | poder especial da classe (recarga de 9 s) |
| P / ESC | pausar e retomar partida |
| ENTER | iniciar no menu ou confirmar ação |
| F1 (no menu) | abrir tela de comandos e regras |
| H (no menu) | abrir histórico de missões persistido |
| M | ligar ou desligar o som |

- Cada aeronave possui **8 pontos de blindagem**.
- O oponente permanece oculto na névoa de guerra: seus disparos só aparecem na tela e emitem o alerta de radar quando cruzam a linha central da arena.
- Projéteis opostos colidem entre si e descontam vida um do outro, permitindo enfraquecer ou derrubar mísseis pesados com tiros normais.

### Classes de naves

| Classe | Modelos | Poder especial |
|---|---|---|
| **Interceptora** | E1105, J39RE, J35RP | **Flares:** absorve até 6 pontos de vida dos projéteis hostis visíveis num raio de 150 |
| **Assalto** | A21RV3, DB5, E128 | **Cluster:** dispara um projétil de 3 de vida que se divide em 5 tiros em leque ao cruzar a linha central ou ao colidir |

## Multiplayer em Rede Local (LAN)

No menu principal, clique em **OPERAR EM REDE (LAN)**:

- **Host (Criar Sala):** inicia um `Server` do KryoNet escutando na porta TCP `45454` (para a partida) e na porta UDP `45455` (para responder à descoberta de salas). O Host é autoritativo sobre a física, colisões e placar, e espelha verticalmente as coordenadas enviadas ao Cliente para que ambos joguem na metade inferior da tela sem vazar a posição oculta na névoa de guerra.
- **Cliente (Entrar em Sala):** descobre salas abertas automaticamente na rede local via `Client.discoverHosts` (UDP `45455`) ou conecta informando o IP e a porta do Host (aceita `127.0.0.1` para rodar duas instâncias no mesmo computador).
- **Listagem de IPs locais:** a classe `DescobertaLan` lista os endereços IPv4 da máquina priorizando adaptadores físicos de Wi-Fi/Ethernet (em especial a faixa `192.168.x.x`) e rebaixando interfaces virtuais (WSL, Hyper-V, Docker, VirtualBox e VMware).
- **Firewall:** na primeira execução em rede local, permita o tráfego do Java em redes privadas nas portas **TCP 45454** e **UDP 45455**.

## Arquitetura de Rede e Sincronização (KryoNet + JavaFX)

No JavaFX, toda atualização de interface gráfica e o laço de simulação da partida (`AnimationTimer`) rodam na **JavaFX Application Thread**. Para evitar travamentos na renderização e condições de corrida (*race conditions*) no estado do `Mundo`, toda a comunicação de rede é delegada ao **KryoNet** em segundo plano e integrada ao laço do jogo por meio de uma fila concorrente.

### 1. Protocolo e Serialização (`ProtocoloLan`)

Todas as mensagens da sessão implementam `MensagemLan` e são serializadas em formato binário pelo **Kryo** (registradas em `ProtocoloLan.registrar`), utilizando a **versão 3** do protocolo:

| Parâmetro | Valor | Finalidade |
|---|---|---|
| `PORTA_TCP_PADRAO` | `45454` | Tráfego principal da partida (handshake, inputs, snapshots e eventos) |
| `PORTA_UDP_DESCOBERTA` | `45455` | Descoberta automática de hosts na LAN via KryoNet |
| `TIMEOUT_CONEXAO_MS` | `3500 ms` | Limite de tempo para estabelecer a conexão inicial |
| `KEEPALIVE_MS` | `1500 ms` | Intervalo de *keep-alive* TCP gerenciado pelo KryoNet |
| `TIMEOUT_INATIVIDADE_MS` | `6000 ms` | Encerramento automático em caso de queda sem aviso |
| Buffers (Escrita / Objeto) | `32768 B` / `8192 B` | Capacidade de serialização dos buffers do KryoNet |

Mensagens trocadas durante o ciclo de vida da partida:
- **Handshake e início:** `Ola`, `BemVindo` e `IniciarPartida`.
- **Tempo real (alta frequência):** `InputJogador` (Cliente → Host) e `SnapshotMundo` com lista de `EstadoProjetil` (Host → Cliente).
- **Eventos e controle:** `EventoRemoto`, `PausaRemota`, `PedidoRevanche` e `Desconectar`.

### 2. Gerenciamento da Conexão (`ConexaoLan`)

Após o *handshake*, `ConexaoLan` encapsula o `EndPoint` do KryoNet (`Server` no Host ou `Client` no Cliente) e a `Connection` TCP ativa:

- **Recepção assíncrona:** um `Listener` registrado no `EndPoint` recebe os objetos desserializados nas threads internas do KryoNet. Pacotes `Desconectar` (ou o callback `disconnected`) encerram a sessão de forma atômica (`AtomicBoolean`) e param o `EndPoint`. As demais mensagens `MensagemLan` são apenas enfileiradas em uma `ConcurrentLinkedQueue<MensagemLan>` (`recebidas`), sem alterar o `Mundo` diretamente.
- **Envio TCP:** chamadas a `ConexaoLan.enviar(...)` despacham diretamente via `connection.sendTCP(mensagem)`.
- **Medição de Ping (RTT):** utiliza o mecanismo nativo do KryoNet, chamando `connection.updateReturnTripTime()` a cada 1 segundo e atualizando `volatile int pingMs` (limitado a `999 ms`).

### 3. Sincronização com a Thread do JavaFX (`MotorJogo` e `SessaoLan`)

A ponte entre a fila `recebidas` da `ConexaoLan` e o estado do jogo acontece sempre na **JavaFX Application Thread**, dispensando travas (`synchronized`) sobre `Mundo`, `Nave` ou `Projetil`:

1. **Início do quadro (`SessaoLan.processarAntesDoQuadro`):** a cada ciclo do `AnimationTimer`, a thread do JavaFX esvazia a fila `recebidas` com `poll()`.
    - No **Host**, espelha (`EspelhoArena`) e aplica o `InputJogador` recebido no `ControladorRemoto`, além de tratar `PausaRemota` e `PedidoRevanche`.
    - No **Cliente**, aplica `EventoRemoto`, `SnapshotMundo` e `PausaRemota`.
2. **Simulação (`Mundo.atualizar`):** o Host simula física, disparos, habilidades, colisões e estatísticas; o Cliente atualiza apenas a renderização e interpolação com base nos dados autoritativos recebidos.
3. **Fim do quadro (`SessaoLan.aposAtualizarMundo`):**
    - O **Host** monta e envia um `SnapshotMundo` já espelhado para a perspectiva do Cliente. Para preservar a névoa de guerra no protocolo, a posição real do Host não é enviada enquanto a partida está em andamento, e projéteis do Host só são incluídos após cruzarem a linha central da arena (com a origem truncada nessa linha).
    - O **Host** também escuta o `BarramentoEventos` e envia `EventoRemoto` para sincronizar áudio, efeitos visuais e o encerramento autoritativo (`FIM_DE_JOGO` com estatísticas espelhadas).
    - O **Cliente** envia seu `InputJogador` atual (movimento, ângulo de mira, gatilho e habilidade).
4. **Pós-partida e revanche (`vigiaForaDePartida`):** ao término da partida, a `SessaoLan` ativa um `AnimationTimer` leve na thread do JavaFX para continuar consumindo a fila `recebidas` na `TelaFimDeJogo`, processando `PedidoRevanche`, `IniciarPartida` ou quedas de conexão.

*(Complementarmente, o áudio em `GerenciadorAudio` também utiliza uma thread daemon própria via `SingleThreadExecutor`, chamada `audio-duelo`, para disparar os clipes `javax.sound.sampled` sem interferir no tempo de quadro do JavaFX nem na rede.)*

## Persistência de Dados

O sistema persiste automaticamente dados entre execuções na pasta `dados/` (já pré-populada no repositório e também incluída no `.jar` para criação automática caso executada em outro diretório):

- `dados/preferencias.properties`: salva nome do piloto, aeronave escolhida, dificuldade da IA e cenário/fase selecionado.
- `dados/historico_partidas.csv`: registra todas as partidas concluídas (modo, fase, adversário, naves, resultado, duração, disparos, acertos e blindagem restante), exibidas na tela **Registro de Missões** (`[H]` no menu).
- Falhas de leitura ou escrita são tratadas e exibidas como avisos amigáveis na interface gráfica.

## Organização dos pacotes

- `duelo.modelo`: entidades e estado do domínio (`Nave`, `Projetil`, `ClasseNave`, `TipoDisparo`, `Lado`, `ObservadorNave`).
- `duelo.nucleo`: laço de quadros (`MotorJogo`), regras e colisões da arena (`Mundo`), captura de entrada (`GerenciadorEntrada`) e estatísticas.
- `duelo.controle`: controladores de nave para jogador local e IA.
- `duelo.eventos`: barramento de eventos para desacoplar mundo, áudio, interface e rede.
- `duelo.persistencia`: repositório de arquivos e modelo de registro de partidas (`RepositorioDados`, `RegistroPartida`).
- `duelo.rede`: descoberta LAN via KryoNet (`DescobertaLan`), protocolo e registro Kryo (`ProtocoloLan`), wrapper da conexão TCP (`ConexaoLan`), controlador remoto (`ControladorRemoto`), espelhamento (`EspelhoArena`) e coordenação da sessão (`SessaoLan`).
- `duelo.visao` e `duelo.audio`: telas JavaFX, renderização baseada em sprites/imagens e gerenciador de som.