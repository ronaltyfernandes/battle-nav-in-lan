package duelo.configuracao;

/**
 * Fases (cenários) disponíveis para a arena de combate.
 */
public enum Fase {

    TERRENO("Terreno", "/duelo/sprites/mapa_terreno.png", "/duelo/sprites/mapa_nuvens.png"),
    GELO("Gelo", "/duelo/sprites/mapaGelo.png", "/duelo/sprites/mapa_nuvens.png");

    private final String rotulo;
    private final String caminhoTerreno;
    private final String caminhoNuvens;

    Fase(String rotulo, String caminhoTerreno, String caminhoNuvens) {
        this.rotulo = rotulo;
        this.caminhoTerreno = caminhoTerreno;
        this.caminhoNuvens = caminhoNuvens;
    }

    public String getRotulo() {
        return rotulo;
    }

    public String getCaminhoTerreno() {
        return caminhoTerreno;
    }

    public String getCaminhoNuvens() {
        return caminhoNuvens;
    }
}
