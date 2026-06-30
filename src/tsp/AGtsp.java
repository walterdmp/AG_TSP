package tsp;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

public class AGtsp {

    ArrayList<Cidade> cidades = new ArrayList<>();
    private int tamPopulacao;
    private int probMutacao;
    private int numeroGeracoes;
    private ArrayList<ArrayList<Cidade>> populacao = new ArrayList<>();
    private ArrayList<Integer> roletaVirtual = new ArrayList<>();

    public AGtsp(int tamPopulacao, int probMutacao, int numeroGeracoes) {
        this.tamPopulacao = tamPopulacao;
        this.probMutacao = probMutacao;
        this.numeroGeracoes = numeroGeracoes;
    }

    public void executar() {
        criarPopulacao();

        for (int i = 0; i < this.numeroGeracoes; i++) {
            gerarRoleta();
            novaPopulacao();
            
            int melhorAtual = obterMelhor();
            double distanciaAtual = 1.0 / fitness(populacao.get(melhorAtual));
            System.out.printf("Geração %d - Melhor distância atual: %.2f\n", (i+1), distanciaAtual);
        }

        int melhor = obterMelhor(); 
        System.out.println("\nMelhor solução encontrada:");
        mostrarRota(populacao.get(melhor));
    }

    public void carregarCidades(String arquivo) {
        String linha;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(arquivo), "UTF-8"))) {
            while ((linha = br.readLine()) != null) {
                String[] dados = linha.split(",");
                String nome = dados[0].trim();
                double x = Double.parseDouble(dados[1]);
                double y = Double.parseDouble(dados[2]);
                Cidade cidade = new Cidade(nome, x, y);
                cidades.add(cidade); 
            }
            System.out.println("Foram carregadas " + cidades.size() + " cidades.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private ArrayList<Cidade> criarCromossomo() {
        ArrayList<Cidade> cromossomo = new ArrayList<>(this.cidades); 
        Collections.shuffle(cromossomo); 
        return cromossomo;
    }

    private void criarPopulacao() {
        for (int i = 0; i < this.tamPopulacao; i++) {
            this.populacao.add(criarCromossomo());
        }
    }

    private double calcularDistancia(Cidade a, Cidade b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        return Math.sqrt(dx * dx + dy * dy);
    }

    private double fitness(ArrayList<Cidade> cromossomo) {
        double distanciaTotal = 0;

        for (int i = 0; i < cromossomo.size() - 1; i++) {
            distanciaTotal += calcularDistancia(cromossomo.get(i), cromossomo.get(i+1));
        }
      
        distanciaTotal += calcularDistancia(cromossomo.get(cromossomo.size() - 1), cromossomo.get(0));

        return (1.0 / distanciaTotal);
    }

    private void gerarRoleta() {
        this.roletaVirtual.clear();
        double somaFitness = 0;

        for (ArrayList<Cidade> cromossomo : this.populacao) {
            somaFitness += fitness(cromossomo);
        }

        for (int i = 0; i < this.populacao.size(); i++) {
            double fit = fitness(this.populacao.get(i));
            int proporcao = (int) ((fit / somaFitness) * 1000); 
            for (int j = 0; j < proporcao; j++) {
                this.roletaVirtual.add(i);
            }
        }
    }

    private int roleta() {
        Random rand = new Random();
        if (this.roletaVirtual.isEmpty()) {
            return rand.nextInt(this.tamPopulacao);
        }
        int posicao = rand.nextInt(this.roletaVirtual.size());
        return this.roletaVirtual.get(posicao);
    }

    public ArrayList<ArrayList<Cidade>> cruzamentoPMX(ArrayList<Cidade> pai1, ArrayList<Cidade> pai2) {
        int tamanho = pai1.size();
        Random rand = new Random();

        int corte1 = rand.nextInt(tamanho);
        int corte2 = rand.nextInt(tamanho);
        if (corte1 > corte2) {
            int temp = corte1;
            corte1 = corte2;
            corte2 = temp;
        }

        ArrayList<Cidade> filho1 = new ArrayList<>(Collections.nCopies(tamanho, null));
        ArrayList<Cidade> filho2 = new ArrayList<>(Collections.nCopies(tamanho, null));

        for (int i = corte1; i <= corte2; i++) {
            filho1.set(i, pai2.get(i));
            filho2.set(i, pai1.get(i));
        }

        preencherPMX(filho1, pai1, pai2);
        preencherPMX(filho2, pai2, pai1);

        ArrayList<ArrayList<Cidade>> filhos = new ArrayList<>();
        filhos.add(filho1);
        filhos.add(filho2);
        return filhos;
    }

    private void preencherPMX(ArrayList<Cidade> filho, ArrayList<Cidade> paiDeOrigem, ArrayList<Cidade> paiDoSegmento) {
        for (int i = 0; i < paiDeOrigem.size(); i++) {
            if (filho.get(i) == null) {
                Cidade geneAInserir = paiDeOrigem.get(i);
                while (filho.contains(geneAInserir)) {
                    int indexNoPaiSegmento = paiDoSegmento.indexOf(geneAInserir);
                    geneAInserir = paiDeOrigem.get(indexNoPaiSegmento);
                }
                filho.set(i, geneAInserir);
            }
        }
    }

    private void mutacao(ArrayList<Cidade> cromossomo) {
        Random rand = new Random();
        if (rand.nextInt(100) < this.probMutacao) {
            int pos1 = rand.nextInt(cromossomo.size());
            int pos2 = rand.nextInt(cromossomo.size());
            
            Cidade temp = cromossomo.get(pos1);
            cromossomo.set(pos1, cromossomo.get(pos2));
            cromossomo.set(pos2, temp);
        }
    }

    private int obterMelhor() {
        int melhor = 0;
        double maiorFitness = fitness(this.populacao.get(0));
        
        for (int i = 1; i < this.populacao.size(); i++) {
            double fitnessAtual = fitness(this.populacao.get(i));
            if (fitnessAtual > maiorFitness) {
                maiorFitness = fitnessAtual;
                melhor = i;
            }
        }
        return melhor;
    }

    private void novaPopulacao() {
        ArrayList<ArrayList<Cidade>> novaPop = new ArrayList<>();
        
        int indexMelhor = obterMelhor();
        novaPop.add(new ArrayList<>(this.populacao.get(indexMelhor)));

        while (novaPop.size() < this.tamPopulacao) {
            int indicePai1 = roleta();
            int indicePai2 = roleta();

            ArrayList<Cidade> pai1 = this.populacao.get(indicePai1);
            ArrayList<Cidade> pai2 = this.populacao.get(indicePai2);

            ArrayList<ArrayList<Cidade>> filhos = cruzamentoPMX(pai1, pai2);

            mutacao(filhos.get(0));
            mutacao(filhos.get(1));

            novaPop.add(filhos.get(0));
            if (novaPop.size() < this.tamPopulacao) {
                novaPop.add(filhos.get(1));
            }
        }
        
        this.populacao = novaPop;
    }

    private void mostrarRota(ArrayList<Cidade> rota) {
        System.out.println("Rota:");
        for (int i = 0; i < rota.size(); i++) {
            System.out.print(rota.get(i).getNome() + " -> ");
        }
        System.out.println(rota.get(0).getNome());
        
        double distancia = 1.0 / fitness(rota);
        System.out.printf("\nDistância total: %.2f\n", distancia);
    }

    public static void main(String[] args) {
        AGtsp ag = new AGtsp(50, 10, 500); 
        ag.carregarCidades("cidades.csv"); 
        ag.executar();
    }
}