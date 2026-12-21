package com.example;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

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
            out.println("Richiesta: " + richiesta);
            out.println("...");
            String analisiRichiesta[] = richiesta.trim().split("[ .]+");
            if (analisiRichiesta.length > 3 || analisiRichiesta.length < 3) {
                out.println("ERR SYNTAX");
            } else {
                if (analisiRichiesta[0].equals("LEGGI")) {
                    out.println("comando corretto...");
                    String nomeFile = analisiRichiesta[1] + ".txt";
                    File cartella = new File("documenti");
                    File file = new File(cartella, nomeFile);

                    System.out.println(file.getAbsolutePath());
                    boolean presente = file.isFile();

                    if (presente) {
                        try (BufferedReader lettoreFile = new BufferedReader(
                        new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                        out.println("OK FILE");
                        out.println();

                        String riga;
                        while ((riga = lettoreFile.readLine()) != null) {
                            out.println(riga);
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                        } else {
                        out.println("ERR NOTFOUND");
                    }
                } else {
                    out.println("ERR UNKNOWNCMD");
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}