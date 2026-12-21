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

public class ServerArchivio {
    public static void main(String[] args) {
        try {
            ServerSocket ss = new ServerSocket(8080);
            System.out.println("Connessione aperta in locale...");
            Socket s = ss.accept();
            System.out.println("Client connesso al Server locale");
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(s.getOutputStream(), true);

            String richiesta = in.readLine();
            System.out.println("Richiesta: " + richiesta);

            String[][] TIPI = {
                {"txt", "text/plain; charset=utf-8"},
                {"md",  "text/markdown; charset=utf-8"},
                {"csv", "text/csv; charset=utf-8"},
            };

            if (richiesta == null || richiesta.trim().isEmpty()) {
                String messaggio = "Richiesta non valida.";
                byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                out.println("ARCH/1.0 400 Bad Request");
                out.println("Content-Type: " + TIPI[0][1]);
                out.println("Content-Length: " + dati.length);
                out.println();
                out.print(messaggio);
                out.flush();
            } else {
                String analisiRichiesta[] = richiesta.trim().split("\\s+");

                if (analisiRichiesta.length != 3) {
                    String messaggio = "Richiesta non valida. Usa: LEGGI /nome ARCH/1.0";
                    byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                    out.println("ARCH/1.0 400 Bad Request");
                    out.println("Content-Type: " + TIPI[0][1]);
                    out.println("Content-Length: " + dati.length);
                    out.println();
                    out.print(messaggio);
                    out.flush();

                } else if (!analisiRichiesta[1].startsWith("/")) {
                    String messaggio = "La risorsa deve iniziare con /.";
                    byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                    out.println("ARCH/1.0 400 Bad Request");
                    out.println("Content-Type: " + TIPI[0][1]);
                    out.println("Content-Length: " + dati.length);
                    out.println();
                    out.print(messaggio);
                    out.flush();

                } else if (!analisiRichiesta[2].startsWith("ARCH/")) {
                    String messaggio = "Versione del protocollo non valida.";
                    byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                    out.println("ARCH/1.0 400 Bad Request");
                    out.println("Content-Type: " + TIPI[0][1]);
                    out.println("Content-Length: " + dati.length);
                    out.println();
                    out.print(messaggio);
                    out.flush();

                } else if (!analisiRichiesta[2].equals("ARCH/1.0")) {
                    String messaggio = "Versione del protocollo non supportata.";
                    byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                    out.println("ARCH/1.0 505 Version Not Supported");
                    out.println("Content-Type: " + TIPI[0][1]);
                    out.println("Content-Length: " + dati.length);
                    out.println();
                    out.print(messaggio);
                    out.flush();

                } else if (!analisiRichiesta[0].equals("LEGGI")) {
                    String messaggio = "Comando non supportato.";
                    byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                    out.println("ARCH/1.0 501 Not Implemented");
                    out.println("Content-Type: " + TIPI[0][1]);
                    out.println("Content-Length: " + dati.length);
                    out.println();
                    out.print(messaggio);
                    out.flush();
                } else {
                    String nomeFile = analisiRichiesta[1].substring(1);

                    if (nomeFile.isEmpty() || nomeFile.contains(".") || nomeFile.contains("/") || nomeFile.contains("\\")) {
                        String messaggio = "Nome file non valido.";
                        byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                        out.println("ARCH/1.0 400 Bad Request");
                        out.println("Content-Type: " + TIPI[0][1]);
                        out.println("Content-Length: " + dati.length);
                        out.println();
                        out.print(messaggio);
                        out.flush();
                    } else {
                        boolean found = false;
                        int counter = 0;
                        do {
                            if (counter >= TIPI.length) {
                                String messaggio = "Il file \"" + nomeFile + "\" non esiste.";
                                byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                                out.println("ARCH/1.0 404 Not Found");
                                out.println("Content-Type: " + TIPI[0][1]);
                                out.println("Content-Length: " + dati.length);
                                out.println();
                                out.print(messaggio);
                                out.flush();
                                break;
                            }
                            File cartella = new File("documenti");
                            File file = new File(cartella, nomeFile + "." + TIPI[counter][0]);
                            System.out.println(file.getAbsolutePath());
                            boolean presente = file.isFile();
                            if (presente) {
                                try {
                                    byte[] dati = Files.readAllBytes(file.toPath());
                                    String contenuto = new String(dati, StandardCharsets.UTF_8);
                                    out.println("ARCH/1.0 200 OK");
                                    out.println("Content-Type: " + TIPI[counter][1]);
                                    out.println("Content-Length: " + dati.length);
                                    out.println();
                                    out.print(contenuto);
                                    out.flush();
                                    break;
                                } catch (IOException e) {
                                    e.printStackTrace();
                                    String messaggio = "Errore nella lettura del file.";
                                    byte[] dati = messaggio.getBytes(StandardCharsets.UTF_8);
                                    out.println("ARCH/1.0 500 Internal Server Error");
                                    out.println("Content-Type: " + TIPI[0][1]);
                                    out.println("Content-Length: " + dati.length);
                                    out.println();
                                    out.print(messaggio);
                                    out.flush();
                                    break;
                                }
                            } else {
                                counter++;
                            }
                        } while (!found);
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