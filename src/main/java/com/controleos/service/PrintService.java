package com.controleos.service;

import com.controleos.model.Client;
import com.controleos.model.Equipment;
import com.controleos.ui.Formats;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;

public final class PrintService {

    private PrintService() {}

    private static String e(Object v) {
        if (v == null) {
            return "";
        }
        String s = String.valueOf(v);
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#x27;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String yesNo(boolean v) {
        return v ? "Sim" : "Não";
    }

    /** Gera a OS em HTML a partir do banco local e abre no navegador para impressão. */
    public static boolean printOs(long clientId) throws SQLException, IOException {
        Client client = ClientService.findById(clientId);
        if (client == null) {
            return false;
        }

        StringBuilder rows = new StringBuilder();
        for (Equipment eq : client.getEquipments()) {
            rows.append("""

                    <h3>Equipamento #%s</h3>
                    <table>
                      <tr><th>Descrição</th><td>%s</td><th>Marca</th><td>%s</td></tr>
                      <tr><th>Modelo</th><td>%s</td><th>Série</th><td>%s</td></tr>
                      <tr><th>Defeito</th><td colspan="3">%s</td></tr>
                      <tr><th>Preço</th><td>R$ %s</td><th>Autorizado</th><td>%s</td></tr>
                      <tr><th>Entrada</th><td>%s</td><th>Saída</th><td>%s</td></tr>
                      <tr><th>Garantia</th><td>%s</td><th>Entrada garantia</th><td>%s</td></tr>
                      <tr><th>Observações</th><td colspan="3">%s</td></tr>
                    </table>""".formatted(
                    eq.getId(), e(eq.getDescription()), e(eq.getBrand()),
                    e(eq.getModel()), e(eq.getSerial()),
                    e(eq.getDefectForRepair()),
                    e(Formats.price(eq.getPrice())), yesNo(eq.isAutorizado()),
                    Formats.date(eq.getEntryDate()), Formats.date(eq.getDepartureDate()),
                    yesNo(eq.isGarantia()), Formats.date(eq.getEntryEquipmentWarranty()),
                    e(eq.getObs())));
        }

        String page = """
                <!DOCTYPE html>
                <html lang="pt-BR"><head><meta charset="utf-8"><title>OS %s</title>
                <style>
                  body { font-family: sans-serif; margin: 2rem; }
                  table { border-collapse: collapse; width: 100%%; margin-bottom: 1rem; }
                  th, td { border: 1px solid #999; padding: 6px; text-align: left; }
                  th { background: #eee; width: 15%%; }
                </style></head>
                <body onload="window.print()">
                  <h1>Ordem de Serviço Nº %s</h1>
                  <table>
                    <tr><th>Cliente</th><td>%s</td><th>CPF</th><td>%s</td></tr>
                    <tr><th>Telefone</th><td>%s</td><th>Email</th><td>%s</td></tr>
                    <tr><th>Endereço</th><td colspan="3">%s</td></tr>
                  </table>
                  %s
                </body></html>""".formatted(
                client.getId(), client.getId(),
                e(client.getName()), e(client.getCpf()),
                e(client.getTelefone()), e(client.getEmail()),
                e(client.getEndereco()), rows);

        Path path = Paths.get(System.getProperty("java.io.tmpdir"), "os_" + client.getId() + ".html");
        Files.writeString(path, page, StandardCharsets.UTF_8);
        openInBrowser(path);
        return true;
    }

    private static void openInBrowser(Path path) throws IOException {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(path.toUri());
            return;
        }
        // Fallback para ambientes onde java.awt.Desktop não funciona (ex.: alguns WMs no Linux)
        String os = System.getProperty("os.name").toLowerCase();
        String[] cmd;
        if (os.contains("win")) {
            cmd = new String[]{"rundll32", "url.dll,FileProtocolHandler", path.toUri().toString()};
        } else if (os.contains("mac")) {
            cmd = new String[]{"open", path.toString()};
        } else {
            cmd = new String[]{"xdg-open", path.toString()};
        }
        new ProcessBuilder(cmd).inheritIO().start();
    }
}
