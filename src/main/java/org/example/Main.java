import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class Main {

    // ===================== CONSTANTES =====================
    private static final String ARQ_CHUVAS = "historico_chuvas.csv";
    private static final String ARQ_MAPA = "mapa_umidade.csv";
    private static final String ARQ_CLASSIFICACAO = "classificacao_talhoes.csv";
    private static final String ARQ_RELATORIO = "relatorio_fazenda.txt";

    private static final int LINHAS = 4;
    private static final int COLUNAS = 4;
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final String[] DIAS = {
            "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo"
    };

    // ===================== DADOS EM MEMÓRIA =====================
    private static final Scanner scanner = new Scanner(System.in);
    private static final double[] chuvas = new double[7];
    private static final double[][] umidade = new double[LINHAS][COLUNAS];
    private static boolean chuvasCadastradas = false;
    private static boolean umidadeCadastrada = false;

    // Registro de uma semana lida do CSV
    private static class Semana {
        String data;
        double media;
        double total;
    }

    // ===================== MAIN =====================
    public static void main(String[] args) {
        carregarMapaSalvo();
        menuPrincipal();
        scanner.close();
    }

    // ===================== MENU =====================
    private static void menuPrincipal() {
        int opcao;

        do {
            System.out.println("\n===== AGROJAVA =====");
            System.out.println("1) Cadastrar Dados");
            System.out.println("2) Exibir Mapa do Campo");
            System.out.println("3) Relatório de Alertas de Irrigação");
            System.out.println("4) Consultar Histórico de Chuvas");
            System.out.println("5) Semana Mais Chuvosa");
            System.out.println("6) Dashboard Climático");
            System.out.println("7) Relatório Gerencial da Fazenda");
            System.out.println("8) Exportar Relatório (relatorio_fazenda.txt)");
            System.out.println("0) Sair");

            opcao = lerInteiro("Escolha uma opção: ");

            switch (opcao) {
                case 1:
                    cadastrarChuvas();
                    cadastrarTalhoes();
                    break;
                case 2:
                    exibirMapaCampo();
                    break;
                case 3:
                    gerarRelatorioIrrigacao();
                    break;
                case 4:
                    consultarHistoricoChuvas();
                    break;
                case 5:
                    exibirSemanaMaisChuvosa();
                    break;
                case 6:
                    gerarDashboardClimatico();
                    break;
                case 7:
                    gerarRelatorioGerencial();
                    break;
                case 8:
                    exportarRelatorio();
                    break;
                case 0:
                    System.out.println("\nEncerrando o AgroJava...");
                    break;
                default:
                    System.out.println("\nOpção inválida!");
            }

        } while (opcao != 0);
    }

    // ===================== RF01 / RF04 - CHUVAS =====================
    private static void cadastrarChuvas() {
        System.out.println("\n--- REGISTRO DE CHUVAS ---");

        String data = lerData("Data da semana (dd/MM/aaaa): ");

        double total = 0;
        for (int i = 0; i < 7; i++) {
            chuvas[i] = lerDouble("Digite o volume de chuva de " + DIAS[i] + " (em mm): ", 0, Double.MAX_VALUE);
            total += chuvas[i];
        }
        double media = total / 7;
        chuvasCadastradas = true;

        System.out.printf("Média semanal: %.1f mm | Total: %s mm%n", media, formatar(total));

        salvarHistoricoChuvas(data, media, total);
    }

    private static void salvarHistoricoChuvas(String data, double media, double total) {
        try {
            boolean novoArquivo = !Files.exists(Paths.get(ARQ_CHUVAS))
                    || Files.size(Paths.get(ARQ_CHUVAS)) == 0;

            // APPEND: nunca sobrescreve semanas anteriores
            try (BufferedWriter bw = Files.newBufferedWriter(Paths.get(ARQ_CHUVAS), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {

                if (novoArquivo) {
                    bw.write("data,seg,ter,qua,qui,sex,sab,dom,media,total");
                    bw.newLine();
                }

                StringBuilder linha = new StringBuilder(data);
                for (int i = 0; i < 7; i++) {
                    linha.append(",").append(formatar(chuvas[i]));
                }
                linha.append(",").append(String.format(Locale.US, "%.1f", media));
                linha.append(",").append(formatar(total));

                bw.write(linha.toString());
                bw.newLine();
            }
            System.out.println("Semana gravada em " + ARQ_CHUVAS + ".");
        } catch (IOException e) {
            System.out.println("Erro ao salvar o histórico de chuvas: " + e.getMessage());
        }
    }

    // ===================== RF05 - CONSULTAR HISTÓRICO =====================
    private static List<Semana> lerHistoricoChuvas() {
        List<Semana> semanas = new ArrayList<>();

        if (!Files.exists(Paths.get(ARQ_CHUVAS))) {
            return semanas;
        }

        try (BufferedReader br = Files.newBufferedReader(Paths.get(ARQ_CHUVAS), StandardCharsets.UTF_8)) {
            String linha = br.readLine(); // ignora o cabeçalho

            while ((linha = br.readLine()) != null) {
                if (linha.trim().isEmpty()) {
                    continue;
                }
                String[] campos = linha.split(",");
                if (campos.length < 10) {
                    continue;
                }
                try {
                    Semana s = new Semana();
                    s.data = campos[0].trim();
                    s.media = Double.parseDouble(campos[8].trim());
                    s.total = Double.parseDouble(campos[9].trim());
                    semanas.add(s);
                } catch (NumberFormatException e) {
                    // linha inválida é ignorada
                }
            }
        } catch (IOException e) {
            System.out.println("Erro ao ler o histórico de chuvas: " + e.getMessage());
        }

        return semanas;
    }

    private static void consultarHistoricoChuvas() {
        List<Semana> semanas = lerHistoricoChuvas();

        System.out.println("\n--- HISTÓRICO DE CHUVAS ---");

        if (semanas.isEmpty()) {
            System.out.println("Nenhuma semana registrada ainda. Use a opção 1.");
            return;
        }

        for (Semana s : semanas) {
            System.out.println("Semana: " + s.data);
            System.out.println("Média: " + formatar(s.media) + " mm");
            System.out.println("Total: " + formatar(s.total) + " mm");
            System.out.println();
        }
    }

    // ===================== RF06 - SEMANA MAIS CHUVOSA =====================
    private static void exibirSemanaMaisChuvosa() {
        List<Semana> semanas = lerHistoricoChuvas();

        System.out.println("\n--- SEMANA MAIS CHUVOSA ---");

        if (semanas.isEmpty()) {
            System.out.println("Nenhuma semana registrada ainda. Use a opção 1.");
            return;
        }

        Semana maior = semanas.get(0);
        for (Semana s : semanas) {
            if (s.total > maior.total) {
                maior = s;
            }
        }

        System.out.println("Semana mais chuvosa:");
        System.out.println(maior.data);
        System.out.println("Total:");
        System.out.println(formatar(maior.total) + " mm");
    }

    // ===================== RF07 - DASHBOARD CLIMÁTICO =====================
    private static void gerarDashboardClimatico() {
        List<Semana> semanas = lerHistoricoChuvas();

        if (semanas.isEmpty()) {
            System.out.println("\nNenhuma semana registrada ainda. Use a opção 1.");
            return;
        }

        double acumulado = 0;
        Semana maisChuvosa = semanas.get(0);
        Semana maisSeca = semanas.get(0);

        for (Semana s : semanas) {
            acumulado += s.total;
            if (s.total > maisChuvosa.total) {
                maisChuvosa = s;
            }
            if (s.total < maisSeca.total) {
                maisSeca = s;
            }
        }

        double mediaGeral = acumulado / semanas.size();

        System.out.println("\n===== DASHBOARD =====");
        System.out.println("Semanas cadastradas: " + semanas.size());
        System.out.println("Volume acumulado: " + formatar(acumulado) + " mm");
        System.out.println("Maior chuva:");
        System.out.println(formatar(maisChuvosa.total) + " mm (semana " + maisChuvosa.data + ")");
        System.out.println("Menor chuva:");
        System.out.println(formatar(maisSeca.total) + " mm (semana " + maisSeca.data + ")");
        System.out.println("Média geral:");
        System.out.printf(Locale.US, "%.1f mm%n", mediaGeral);
    }

    // ===================== RF02 / RF08 - TALHÕES =====================
    private static void cadastrarTalhoes() {
        System.out.println("\n--- UMIDADE DOS TALHÕES ---");

        for (int i = 0; i < LINHAS; i++) {
            for (int j = 0; j < COLUNAS; j++) {
                umidade[i][j] = lerDouble("Digite a umidade do talhão " + nomeTalhao(i, j) + " (%): ", 0, 100);
            }
        }

        umidadeCadastrada = true;

        salvarMapaTalhoes();
        salvarClassificacaoTalhoes();

        System.out.println("\nDados cadastrados com sucesso!");
    }

    private static void salvarMapaTalhoes() {
        try (BufferedWriter bw = Files.newBufferedWriter(Paths.get(ARQ_MAPA), StandardCharsets.UTF_8)) {
            bw.write("talhao,umidade");
            bw.newLine();
            for (int i = 0; i < LINHAS; i++) {
                for (int j = 0; j < COLUNAS; j++) {
                    bw.write(nomeTalhao(i, j) + "," + formatar(umidade[i][j]));
                    bw.newLine();
                }
            }
            System.out.println("Mapa de umidade salvo em " + ARQ_MAPA + " (16 talhões).");
        } catch (IOException e) {
            System.out.println("Erro ao salvar o mapa de umidade: " + e.getMessage());
        }
    }

    // RF09 - arquivo com a classificação de cada talhão
    private static void salvarClassificacaoTalhoes() {
        try (BufferedWriter bw = Files.newBufferedWriter(Paths.get(ARQ_CLASSIFICACAO), StandardCharsets.UTF_8)) {
            bw.write("talhao,umidade,status");
            bw.newLine();
            for (int i = 0; i < LINHAS; i++) {
                for (int j = 0; j < COLUNAS; j++) {
                    bw.write(nomeTalhao(i, j) + "," + formatar(umidade[i][j]) + ","
                            + classificarTalhao(umidade[i][j]));
                    bw.newLine();
                }
            }
            System.out.println("Classificação salva em " + ARQ_CLASSIFICACAO + ".");
        } catch (IOException e) {
            System.out.println("Erro ao salvar a classificação dos talhões: " + e.getMessage());
        }
    }

    // Carrega o mapa salvo para que os relatórios funcionem após reiniciar o programa
    private static void carregarMapaSalvo() {
        if (!Files.exists(Paths.get(ARQ_MAPA))) {
            return;
        }

        double[][] temp = new double[LINHAS][COLUNAS];
        int carregados = 0;

        try (BufferedReader br = Files.newBufferedReader(Paths.get(ARQ_MAPA), StandardCharsets.UTF_8)) {
            String linha = br.readLine(); // cabeçalho

            while ((linha = br.readLine()) != null) {
                String[] campos = linha.split(",");
                if (campos.length < 2 || campos[0].trim().length() != 2) {
                    continue;
                }
                try {
                    int i = campos[0].trim().toUpperCase().charAt(0) - 'A';
                    int j = campos[0].trim().charAt(1) - '1';
                    if (i >= 0 && i < LINHAS && j >= 0 && j < COLUNAS) {
                        temp[i][j] = Double.parseDouble(campos[1].trim());
                        carregados++;
                    }
                } catch (NumberFormatException e) {
                    // linha inválida é ignorada
                }
            }
        } catch (IOException e) {
            return;
        }

        if (carregados == LINHAS * COLUNAS) {
            for (int i = 0; i < LINHAS; i++) {
                System.arraycopy(temp[i], 0, umidade[i], 0, COLUNAS);
            }
            umidadeCadastrada = true;
        }
    }

    private static void exibirMapaCampo() {
        if (!exigirUmidade()) {
            return;
        }

        System.out.println("\n--- MAPA DE UMIDADE DO CAMPO ---");

        System.out.print("     ");
        for (int j = 0; j < COLUNAS; j++) {
            System.out.printf("%-20s", "Coluna " + (j + 1));
        }
        System.out.println();

        for (int i = 0; i < LINHAS; i++) {
            System.out.print("  " + (char) ('A' + i) + "  ");
            for (int j = 0; j < COLUNAS; j++) {
                String celula = String.format("%.1f%% %s", umidade[i][j], classificarTalhao(umidade[i][j]));
                System.out.printf("%-20s", celula);
            }
            System.out.println();
        }
    }

    // ===================== RF09 - CLASSIFICAÇÃO =====================
    // < 20 Crítico | 20 a 30 Atenção | > 30 Adequado
    private static String classificarTalhao(double u) {
        if (u < 20) {
            return "Crítico";
        } else if (u <= 30) {
            return "Atenção";
        }
        return "Adequado";
    }

    // ===================== RF10 - RELATÓRIO DE IRRIGAÇÃO =====================
    private static String montarAlertas() {
        StringBuilder sb = new StringBuilder();
        sb.append("===== ALERTAS =====\n");

        int total = 0;
        for (int i = 0; i < LINHAS; i++) {
            for (int j = 0; j < COLUNAS; j++) {
                String status = classificarTalhao(umidade[i][j]);
                if (!status.equals("Adequado")) {
                    sb.append(nomeTalhao(i, j)).append(" - ").append(status).append("\n");
                    total++;
                }
            }
        }

        if (total == 0) {
            sb.append("Nenhum talhão necessita de irrigação.\n");
        }
        sb.append("Total de alertas: ").append(total).append("\n");
        return sb.toString();
    }

    private static void gerarRelatorioIrrigacao() {
        if (!exigirUmidade()) {
            return;
        }

        System.out.println("\n--- RELATÓRIO DE ALERTAS DE IRRIGAÇÃO ---");

        // RF01: média semanal e dia mais chuvoso da semana cadastrada nesta execução
        if (chuvasCadastradas) {
            double soma = 0;
            int maiorChuva = 0;
            for (int i = 0; i < 7; i++) {
                soma += chuvas[i];
                if (chuvas[i] > chuvas[maiorChuva]) {
                    maiorChuva = i;
                }
            }
            System.out.printf("Média semanal de chuva: %.2f mm%n", soma / 7);
            System.out.printf("Dia com maior índice de chuva: %s (%.2f mm)%n%n",
                    DIAS[maiorChuva], chuvas[maiorChuva]);
        }

        System.out.print(montarAlertas());
    }

    // ===================== RF11 - RELATÓRIO GERENCIAL =====================
    private static String montarCorpoGerencial() {
        double soma = 0;
        int criticos = 0;
        int atencao = 0;
        int adequados = 0;
        int iSeco = 0, jSeco = 0, iUmido = 0, jUmido = 0;

        for (int i = 0; i < LINHAS; i++) {
            for (int j = 0; j < COLUNAS; j++) {
                double u = umidade[i][j];
                soma += u;

                String status = classificarTalhao(u);
                if (status.equals("Crítico")) {
                    criticos++;
                } else if (status.equals("Atenção")) {
                    atencao++;
                } else {
                    adequados++;
                }

                if (u < umidade[iSeco][jSeco]) {
                    iSeco = i;
                    jSeco = j;
                }
                if (u > umidade[iUmido][jUmido]) {
                    iUmido = i;
                    jUmido = j;
                }
            }
        }

        int totalTalhoes = LINHAS * COLUNAS;
        double media = soma / totalTalhoes;
        double percIrrigacao = (criticos + atencao) * 100.0 / totalTalhoes;

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US, "Media Geral: %.1f%%%n", media));
        sb.append("Talhoes Criticos: ").append(criticos).append("\n");
        sb.append("Talhoes em Atencao: ").append(atencao).append("\n");
        sb.append("Talhoes Adequados: ").append(adequados).append("\n");
        sb.append("Necessidade de Irrigacao:\n");
        sb.append(String.format(Locale.US, "%.1f%%%n", percIrrigacao));
        sb.append("Talhao mais seco:\n");
        sb.append(nomeTalhao(iSeco, jSeco)).append(" - ").append(formatar(umidade[iSeco][jSeco])).append("%\n");
        sb.append("Talhao mais umido:\n");
        sb.append(nomeTalhao(iUmido, jUmido)).append(" - ").append(formatar(umidade[iUmido][jUmido])).append("%\n");
        return sb.toString();
    }

    private static void gerarRelatorioGerencial() {
        if (!exigirUmidade()) {
            return;
        }
        System.out.println("\n===== RELATORIO DA FAZENDA =====");
        System.out.print(montarCorpoGerencial());
    }

    // ===================== RF12 - EXPORTAÇÃO =====================
    private static void exportarRelatorio() {
        if (!exigirUmidade()) {
            return;
        }

        String hoje = LocalDate.now().format(FORMATO_DATA);

        try (BufferedWriter bw = Files.newBufferedWriter(Paths.get(ARQ_RELATORIO), StandardCharsets.UTF_8)) {
            bw.write("===== RELATORIO DA FAZENDA =====");
            bw.newLine();
            bw.write("Data: " + hoje);
            bw.newLine();
            bw.write(montarCorpoGerencial());
            bw.newLine();
            bw.write(montarAlertas());
            System.out.println("\nRelatório exportado para " + ARQ_RELATORIO + ".");
        } catch (IOException e) {
            System.out.println("Erro ao exportar o relatório: " + e.getMessage());
        }
    }

    // ===================== AUXILIARES =====================
    private static boolean exigirUmidade() {
        if (!umidadeCadastrada) {
            System.out.println("\nCadastre os dados primeiro! Utilize a opção 1.");
            return false;
        }
        return true;
    }

    private static String nomeTalhao(int linha, int coluna) {
        return "" + (char) ('A' + linha) + (coluna + 1);
    }

    // Remove ".0" de números inteiros (70.0 -> 70) e limita casas decimais
    private static String formatar(double valor) {
        if (valor == Math.rint(valor)) {
            return String.valueOf((long) valor);
        }
        String s = String.format(Locale.US, "%.2f", valor);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static int lerInteiro(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String entrada = scanner.nextLine().trim();
            try {
                return Integer.parseInt(entrada);
            } catch (NumberFormatException e) {
                System.out.println("Entrada inválida! Digite um número inteiro.");
            }
        }
    }

    // Aceita ponto ou vírgula como separador decimal
    private static double lerDouble(String mensagem, double min, double max) {
        while (true) {
            System.out.print(mensagem);
            String entrada = scanner.nextLine().trim().replace(',', '.');
            try {
                double valor = Double.parseDouble(entrada);
                if (valor < min || valor > max) {
                    System.out.println("Valor fora do intervalo permitido.");
                } else {
                    return valor;
                }
            } catch (NumberFormatException e) {
                System.out.println("Entrada inválida! Digite um número.");
            }
        }
    }

    private static String lerData(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String entrada = scanner.nextLine().trim();
            try {
                LocalDate data = LocalDate.parse(entrada, FORMATO_DATA);
                return data.format(FORMATO_DATA);
            } catch (DateTimeParseException e) {
                System.out.println("Data inválida! Use o formato dd/MM/aaaa (ex.: 10/11/2026).");
            }
        }
    }
}