package com.aoe2;

import java.net.URI;
import java.util.concurrent.TimeUnit;

/**
 * Hello world!
 */
public class App {
    public static void main(String[] args) {
        long targetPlayerId = 2903706; // Replace with the actual player ID you want to track
        try {
            //URL WebSocket from the AoE2 server
            URI serverUri = new URI("wss://aoe2recs.com/dashboard/overlay-api/");
            //Create a new WebSocket client
            Aoe2WebSocketClient client = new Aoe2WebSocketClient(serverUri, targetPlayerId);
            //Connect to the server
            client.connect();
            //  wait for the connection to be established for a maximum of 10 seconds
            if (!client.connectBlocking(10, TimeUnit.SECONDS)) {
                System.err.println("No se pudo conectar dentro del tiempo de espera.");
                return;
            }
            System.out.println("El cliente está conectado. Esperando mensajes...");

            // This will keep the main thread alive to receive messages
            client.awaitConnectionTermination();

            System.out.println("Conexión terminada.");

        } catch (Exception e) {
            //Handle any exceptions that occur during connection
            System.err.println("Error connecting to the WebSocket server: " + e.getMessage());
        }
    }
}
