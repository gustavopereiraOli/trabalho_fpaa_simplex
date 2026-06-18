import java.util.Arrays;

public class AlgoritmoSimplex {

    private static final double INFINITO = Double.MAX_VALUE;
    private static final double EPSILON = 1e-9;

    private int numeroRestriçoes;
    private int numeroVariaveis;
    private int[] variaveisBasicas;
    private int[] variaveisNaoBasicas;
    private double[][] coeficientes;
    private double[] valorLadoDireito;
    private double[] coeficientesObjetivo;
    private double valorObjetivo;

    public AlgoritmoSimplex(double[][] matrizA, double[] vetorB, double[] vetorC) {
        this.numeroRestriçoes = matrizA.length;
        this.numeroVariaveis = vetorC.length;
        inicializarSlackForm(matrizA, vetorB, vetorC);
    }

    private void inicializarSlackForm(double[][] matrizA, double[] vetorB, double[] vetorC) {

        int m = numeroRestriçoes;
        int n = numeroVariaveis;

        // Criamos o conjunto de variáveis não básicas.
        // Variáveis não básicas são aquelas que inicialmente ficam fixadas em zero.
        // Nesse caso, são as variáveis originais do problema: x1, x2, ..., xn.

        variaveisNaoBasicas = new int[n];
        for (int j = 0; j < n; j++)
            variaveisNaoBasicas[j] = j;

        // Criamos o conjunto de variáveis básicas.
        // Variáveis básicas representam a solução atual.
        // Inicialmente usamos as variáveis de folga como básicas.
        // Elas surgem quando transformamos restrições do tipo <= em equações.

        variaveisBasicas = new int[m];
        for (int i = 0; i < m; i++)
            variaveisBasicas[i] = n + i;

        // Copiamos a matriz A do problema.
        // Essa matriz armazena os coeficientes das restrições.
        // Cada linha representa uma restrição e cada coluna uma variável.

        coeficientes = new double[m][n];
        for (int i = 0; i < m; i++)
            for (int j = 0; j < n; j++)
                coeficientes[i][j] = matrizA[i][j];

        // vetorB representa o lado direito das restrições.
        // Esses valores determinam o valor inicial das variáveis básicas.

        valorLadoDireito = Arrays.copyOf(vetorB, m);

        // vetorC representa os coeficientes da função objetivo.
        // Ele define quanto cada variável contribui para o valor de z.

        coeficientesObjetivo = Arrays.copyOf(vetorC, n);

        // Inicialmente o valor da função objetivo é zero.
        // Isso acontece porque todas as variáveis não básicas começam valendo zero.

        valorObjetivo = 0.0;
    }

    public double[] executarSimplex() {

        // Mostramos o estado inicial do problema.
        // Nesse momento temos uma solução básica viável inicial.

        imprimirSlackForm("Slack form inicial");

        int iteracao = 1;

        // O algoritmo funciona iterativamente.
        // A cada repetição tentamos melhorar o valor da função objetivo.

        while (true) {

            System.out.println("\n── Iteração " + iteracao + " " + "─".repeat(46));

            // Primeiro precisamos escolher qual variável entra na base.
            // A ideia é escolher uma variável que consiga aumentar o valor de z.

            int indiceEntrada = escolherVariavelQueEntra();

            // Se não existir nenhuma variável capaz de melhorar z,
            // significa que encontramos a solução ótima.

            if (indiceEntrada == -1) {
                System.out.println("Nenhum coeficiente positivo → solução ótima encontrada.");
                break;
            }

            System.out.printf("Entra: x_%d  (coef. objetivo = %.4f)%n",
                    variaveisNaoBasicas[indiceEntrada] + 1,
                    coeficientesObjetivo[indiceEntrada]);

            // Agora escolhemos qual variável deve sair da base.
            // Isso é necessário para manter a solução viável.

            int indiceSaida = escolherVariavelQueSai(indiceEntrada);

            // Se nenhuma restrição limitar o crescimento da variável que entrou,
            // o problema é ilimitado.
            // Ou seja, z pode crescer indefinidamente.

            if (indiceSaida == -1) {
                System.out.println("Problema ilimitado.");
                return null;
            }

            // Aqui executamos o pivotamento.
            // Essa é a operação central do algoritmo.
            // Ela troca a variável que entrou pela variável que saiu.

            pivotear(indiceSaida, indiceEntrada);

            imprimirSlackForm("Após pivô");

            iteracao++;
        }

        // Quando o algoritmo termina, extraímos a solução final.

        return extrairSolucao();
    }

    private int escolherVariavelQueEntra() {

        // Essa função decide qual variável não básica deve entrar na base.
        // Queremos escolher uma variável capaz de melhorar o valor de z.

        int melhor = -1;

        // Percorremos todas as variáveis não básicas.

        for (int j = 0; j < variaveisNaoBasicas.length; j++) {

            // Se o coeficiente da variável na função objetivo for positivo,
            // significa que aumentar essa variável melhora z.

            if (coeficientesObjetivo[j] > EPSILON) {

                // Aqui aplicamos a Regra de Bland.
                // Escolhemos a variável de menor índice.
                // Essa regra evita ciclos infinitos em casos degenerados.

                if (melhor == -1 || variaveisNaoBasicas[j] < variaveisNaoBasicas[melhor])
                    melhor = j;
            }
        }

        // Se nenhuma variável positiva existir,
        // não é possível melhorar a solução atual.

        return melhor;
    }

    private int escolherVariavelQueSai(int indiceEntrada) {

        // Depois de escolher quem entra,
        // precisamos descobrir quem sai da base.

        int melhor = -1;

        // Começamos assumindo uma razão infinita.
        // Vamos procurar a menor razão possível.

        double menorRazao = INFINITO;

        // Percorremos todas as restrições.

        for (int i = 0; i < variaveisBasicas.length; i++) {

            double coef = coeficientes[i][indiceEntrada];

            // Só consideramos coeficientes positivos.
            // Se o coeficiente for negativo ou zero,
            // essa restrição não limita o crescimento da variável.

            if (coef > EPSILON) {

                // Aplicamos a regra da razão mínima.
                // Essa fórmula calcula o limite máximo permitido.

                double razao = valorLadoDireito[i] / coef;

                // Escolhemos a menor razão encontrada.
                // Isso garante que continuamos em uma solução viável.

                if (razao < menorRazao - EPSILON ||
                        (Math.abs(razao - menorRazao) < EPSILON &&
                                variaveisBasicas[i] < variaveisBasicas[melhor])) {

                    menorRazao = razao;
                    melhor = i;
                }
            }
        }

        return melhor;
    }

    private void pivotear(int indiceSaida, int indiceEntrada) {

        int m = numeroRestriçoes;
        int n = variaveisNaoBasicas.length;

        // O pivô é o elemento que conecta
        // a variável que entra com a variável que sai.

        double pivo = coeficientes[indiceSaida][indiceEntrada];

        // PRIMEIRA ETAPA:
        // Dividimos a linha pivô pelo valor do pivô.
        // Isso isola a variável que vai entrar na base.

        valorLadoDireito[indiceSaida] /= pivo;

        for (int j = 0; j < n; j++)
            coeficientes[indiceSaida][j] /= pivo;

        coeficientes[indiceSaida][indiceEntrada] = 1.0 / pivo;

        // SEGUNDA ETAPA:
        // Atualizamos todas as outras restrições.
        // Eliminamos a variável que entrou das demais equações.

        for (int i = 0; i < m; i++) {

            if (i == indiceSaida)
                continue;

            double fator = coeficientes[i][indiceEntrada];

            valorLadoDireito[i] -= fator * valorLadoDireito[indiceSaida];

            for (int j = 0; j < n; j++)
                coeficientes[i][j] -= fator * coeficientes[indiceSaida][j];

            coeficientes[i][indiceEntrada] = -fator * coeficientes[indiceSaida][indiceEntrada];
        }

        // TERCEIRA ETAPA:
        // Atualizamos a função objetivo.
        // Como a base mudou, z precisa ser recalculado.

        double fatorObj = coeficientesObjetivo[indiceEntrada];

        valorObjetivo += fatorObj * valorLadoDireito[indiceSaida];

        for (int j = 0; j < n; j++)
            coeficientesObjetivo[j] -= fatorObj * coeficientes[indiceSaida][j];

        coeficientesObjetivo[indiceEntrada] = -fatorObj * coeficientes[indiceSaida][indiceEntrada];

        // QUARTA ETAPA:
        // Trocamos as variáveis entre os conjuntos.
        // Quem entrou vira variável básica.
        // Quem saiu vira variável não básica.

        int temp = variaveisBasicas[indiceSaida];

        variaveisBasicas[indiceSaida] = variaveisNaoBasicas[indiceEntrada];

        variaveisNaoBasicas[indiceEntrada] = temp;
    }

    private double[] extrairSolucao() {
        int n = numeroVariaveis;
        double[] solucao = new double[n]; // zerado por padrão

        for (int i = 0; i < variaveisBasicas.length; i++) {
            int idx = variaveisBasicas[i];
            if (idx < n)
                solucao[idx] = valorLadoDireito[i];
        }
        return solucao;
    }

    private void imprimirSlackForm(String titulo) {
    System.out.println();
    System.out.println("======================================================");
    System.out.println("  " + titulo.toUpperCase());
    System.out.println("======================================================");

    // Função objetivo
    System.out.printf("z  = %8.4f", valorObjetivo);
    for (int j = 0; j < variaveisNaoBasicas.length; j++) {
        if (Math.abs(coeficientesObjetivo[j]) > EPSILON) {
            System.out.printf("  %+8.4f*x%-2d",
                    coeficientesObjetivo[j],
                    variaveisNaoBasicas[j] + 1);
        }
    }
    System.out.println("\n");

    // Restrições
    for (int i = 0; i < variaveisBasicas.length; i++) {
        System.out.printf("x%-2d = %8.4f",
                variaveisBasicas[i] + 1,
                valorLadoDireito[i]);

        for (int j = 0; j < variaveisNaoBasicas.length; j++) {
            if (Math.abs(coeficientes[i][j]) > EPSILON) {
                System.out.printf("  %+-8.4f*x%-2d",
                        -coeficientes[i][j],
                        variaveisNaoBasicas[j] + 1);
            }
        }
        System.out.println();
    }

    System.out.println("======================================================");
}

    // ════════════════════════════════════════════════════════
    // SECAO 10 — EXEMPLO DE EXECUÇÃO (CLRS, Seção 29.3)
    //
    // Maximizar: z = 3x₁ + x₂ + 2x₃
    // Sujeito a: x₁ + x₂ + 3x₃ ≤ 30
    // 2x₁ + 2x₂ + 5x₃ ≤ 24
    // 4x₁ + x₂ + 2x₃ ≤ 36
    // x₁, x₂, x₃ ≥ 0
    //
    // Solução ótima esperada: x₁=8, x₂=4, x₃=0, z*=28
    // ════════════════════════════════════════════════════════

    public static void main(String[] args) {
        double[][] matrizA = {
                { 1, 1, 3 },
                { 2, 2, 5 },
                { 4, 1, 2 }
        };
        double[] vetorB = { 30, 24, 36 };
        double[] vetorC = { 3, 1, 2 };

        AlgoritmoSimplex simplex = new AlgoritmoSimplex(matrizA, vetorB, vetorC);
        double[] solucao = simplex.executarSimplex();

        if (solucao != null) {
            System.out.println("\n" + "═".repeat(50));
            System.out.println("SOLUÇÃO ÓTIMA");
            for (int i = 0; i < solucao.length; i++)
                System.out.printf("  x_%d = %.2f%n", i + 1, solucao[i]);
            System.out.printf("  z*  = %.2f%n", simplex.valorObjetivo);
        }
    }
}