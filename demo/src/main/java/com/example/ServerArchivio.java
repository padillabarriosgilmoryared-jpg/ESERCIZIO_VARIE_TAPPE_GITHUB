package com.example;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public class ServerArchivio {

    private static void inviaRisposta(PrintWriter out, int codice, String frase, String tipoMime, byte[] dati) {
        String contenuto = new String(dati, StandardCharsets.UTF_8);
        out.println("ARCH/1.0 " + codice + " " + frase);
        out.println("Content-Type: " + tipoMime);
        out.println("Content-Length: " + dati.length);
        out.println();
        out.print(contenuto);
        out.flush();
        System.out.println("-> Risposta: " + codice + " " + frase);
    }

    private static void inviaErrore(PrintWriter out, int codice, String frase, String messaggio) {
        byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
        inviaRisposta(out, codice, frase, "text/plain; charset=utf-8", dati);
    }

    private static String estraiTipoBase(String mimeCompleto) {
        int puntoEVirgola = mimeCompleto.indexOf(';');
        if (puntoEVirgola != -1) {
            return mimeCompleto.substring(0, puntoEVirgola).trim().toLowerCase();
        }
        return mimeCompleto.trim().toLowerCase();
    }

    public static void main(String[] args) {
        String[][] TIPI = {
            {"txt", "text/plain; charset=utf-8"},
            {"md",  "text/markdown; charset=utf-8"},
            {"csv", "text/csv; charset=utf-8"},
        };

        try {
            ServerSocket ss = new ServerSocket(8080);
            System.out.println("Connessione aperta in locale...");
            Socket s = ss.accept();
            System.out.println("Client connesso al Server locale");
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(s.getOutputStream(), true);

            String richiesta = in.readLine();
            if (richiesta == null) {
                s.close();
                ss.close();
                return;
            }
            System.out.println(richiesta);

            Map<String, String> headers = new HashMap<>();
            boolean headerValido = true;
            boolean connessioneChiusaPrima = false;

            while (true) {
                String rigaHeader = in.readLine();
                if (rigaHeader == null) {
                    connessioneChiusaPrima = true;
                    break;
                }
                System.out.println(rigaHeader);
                if (rigaHeader.isEmpty()) {
                    break;
                }
                int duePunti = rigaHeader.indexOf(':');
                if (duePunti == -1) {
                    headerValido = false;
                } else {
                    String chiave = rigaHeader.substring(0, duePunti).trim().toLowerCase();
                    String valore = rigaHeader.substring(duePunti + 1).trim();
                    headers.put(chiave, valore);
                }
            }

            if (connessioneChiusaPrima) {
                System.out.println("Connessione chiusa prima della riga vuota: richiesta abbandonata.");
                s.close();
                ss.close();
                return;
            }

            if (headers.containsKey("user-agent")) {
                System.out.println("[User-Agent] " + headers.get("user-agent"));
            }

            if (!headerValido) {
                inviaErrore(out, 400, "Bad Request", "Intestazione non valida: manca ':'.");
            } else if (richiesta.trim().isEmpty()) {
                inviaErrore(out, 400, "Bad Request", "Richiesta vuota.");
            } else {
                String analisiRichiesta[] = richiesta.trim().split("\\s+");

                if (analisiRichiesta.length != 3) {
                    inviaErrore(out, 400, "Bad Request", "Richiesta non valida. Usa: LEGGI /nome ARCH/1.0");
                } else if (!analisiRichiesta[1].startsWith("/")) {
                    inviaErrore(out, 400, "Bad Request", "La risorsa deve iniziare con /.");
                } else if (!analisiRichiesta[2].startsWith("ARCH/")) {
                    inviaErrore(out, 400, "Bad Request", "Versione del protocollo non valida.");
                } else if (!analisiRichiesta[2].equals("ARCH/1.0")) {
                    inviaErrore(out, 505, "Version Not Supported", "Versione del protocollo non supportata.");
                } else if (!analisiRichiesta[0].equals("LEGGI")) {
                    inviaErrore(out, 501, "Not Implemented", "Comando non supportato.");
                } else {
                    String nomeFile = analisiRichiesta[1].substring(1);

                    if (nomeFile.isEmpty() || nomeFile.contains(".") || nomeFile.contains("/") || nomeFile.contains("\\")) {
                        inviaErrore(out, 400, "Bad Request", "Nome file non valido.");
                    } else {
                        File cartella = new File("documenti");
                        String acceptHeader = headers.get("accept");

                        boolean usaOrdineDefault = (acceptHeader == null || acceptHeader.trim().isEmpty());
                        String[] tipiAccettati = null;

                        if (!usaOrdineDefault) {
                            tipiAccettati = acceptHeader.split(",");
                            for (int i = 0; i < tipiAccettati.length; i++) {
                                tipiAccettati[i] = estraiTipoBase(tipiAccettati[i]);
                                if (tipiAccettati[i].equals("*/*")) {
                                    usaOrdineDefault = true;
                                    break;
                                }
                            }
                        }

                        File fileTrovato = null;
                        String mimeTrovato = null;

                        if (usaOrdineDefault) {
                            for (int i = 0; i < TIPI.length; i++) {
                                File file = new File(cartella, nomeFile + "." + TIPI[i][0]);
                                if (file.isFile()) {
                                    fileTrovato = file;
                                    mimeTrovato = TIPI[i][1];
                                    break;
                                }
                            }
                        } else {
                            for (int j = 0; j < tipiAccettati.length; j++) {
                                String tipoRichiesto = tipiAccettati[j];
                                for (int i = 0; i < TIPI.length; i++) {
                                    if (estraiTipoBase(TIPI[i][1]).equals(tipoRichiesto)) {
                                        File file = new File(cartella, nomeFile + "." + TIPI[i][0]);
                                        if (file.isFile()) {
                                            fileTrovato = file;
                                            mimeTrovato = TIPI[i][1];
                                            break;
                                        }
                                    }
                                }
                                if (fileTrovato != null) {
                                    break;
                                }
                            }
                        }

                        if (fileTrovato != null) {
                            try {
                                byte[] dati = Files.readAllBytes(fileTrovato.toPath());
                                inviaRisposta(out, 200, "OK", mimeTrovato, dati);
                            } catch (IOException e) {
                                e.printStackTrace();
                                inviaErrore(out, 500, "Internal Server Error", "Errore nella lettura del file.");
                            }
                        } else {
                            boolean esisteAltroTipo = false;
                            if (!usaOrdineDefault) {
                                for (int i = 0; i < TIPI.length; i++) {
                                    File file = new File(cartella, nomeFile + "." + TIPI[i][0]);
                                    if (file.isFile()) {
                                        esisteAltroTipo = true;
                                        break;
                                    }
                                }
                            }

                            if (esisteAltroTipo) {
                                inviaErrore(out, 406, "Not Acceptable", "Il file \"" + nomeFile + "\" esiste ma non in un formato accettato.");
                            } else {
                                inviaErrore(out, 404, "Not Found", "Il file \"" + nomeFile + "\" non esiste.");
                            }
                        }
                    }
                }
            }

            s.close();
            ss.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}