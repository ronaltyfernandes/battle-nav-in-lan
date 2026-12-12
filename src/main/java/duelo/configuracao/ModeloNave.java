package duelo.configuracao;

import duelo.modelo.ClasseNave;

/** Modelos de aeronaves disponíveis no hangar e caminhos de suas sprites. */
public enum ModeloNave {

    E1105("E1105", "/duelo/sprites/e1105.png", ClasseNave.INTERCEPTORA),
    J39RE("J39RE", "/duelo/sprites/j39re.png", ClasseNave.INTERCEPTORA),
    J35RP("J35RP", "/duelo/sprites/j35rp.png", ClasseNave.INTERCEPTORA),
    A21RV3("A21RV3", "/duelo/sprites/a21rv3.png", ClasseNave.ASSALTO),
    DB5("DB5", "/duelo/sprites/db5.png", ClasseNave.ASSALTO),
    E128("E128", "/duelo/sprites/e128.png", ClasseNave.ASSALTO);

    private final String nome;
    private final String caminhoRecurso;
    private final ClasseNave classe;

    ModeloNave(String nome, String caminhoRecurso, ClasseNave classe) {
        this.nome = nome;
        this.caminhoRecurso = caminhoRecurso;
        this.classe = classe;
    }

    public ClasseNave getClasse() {
        return classe;
    }

    public String getNome() {
        return nome;
    }

    public String getCaminhoRecurso() {
        return caminhoRecurso;
    }

    /** Folha de sprites 5x12 (células 40x40) com inclinação lateral e propulsão frente/cruzeiro/ré. */
    public String getCaminhoRecursoMovimento() {
        return caminhoRecurso.replace(".png", "_movimento.png");
    }

    public String getCaminhoRecursoMovimentoEsgotado() {
        return caminhoRecurso.replace(".png", "_movimento_esgotado.png");
    }

    public String getCaminhoRecursoMovimentoClarao() {
        return caminhoRecurso.replace(".png", "_movimento_clarao.png");
    }
}
