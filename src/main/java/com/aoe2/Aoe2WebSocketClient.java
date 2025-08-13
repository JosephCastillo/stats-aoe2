package com.aoe2;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import com.google.gson.*;

import java.net.URI;
import java.util.concurrent.CountDownLatch;


/**
 * A class representing a WebSocket client for AoE2.
 */
public class Aoe2WebSocketClient extends WebSocketClient {

    private final long targetPlayerId;
    private final CountDownLatch closeLatch = new CountDownLatch(1); // Used to keep the main thread alive

    public Aoe2WebSocketClient(URI serverUri, long targetPlayerId) {
        super(serverUri);
        this.targetPlayerId = targetPlayerId;
        System.out.println("WebSocket client initialized for player ID: " + targetPlayerId);
    }

    @Override
    public void onOpen(ServerHandshake serverHandshake) {

        try {
            //1️⃣ Enviar overlay
            String overlayMsg = "{\"overlay\":" + targetPlayerId + "}";
            send(overlayMsg);

            System.out.println("Mensaje enviado correctamente.");
        } catch (Exception e) {
            System.err.println("Error sending overlay message: " + e.getMessage());
        }
    }

    @Override
    public void onMessage(String message) {
        System.out.println("Received message: " + message);
        try {
            JsonElement element = JsonParser.parseString(message);

            if (!element.isJsonObject()) {
                return;
            }

            JsonObject json = element.getAsJsonObject();
            // 1. Check if the JSON object has the required fields
            if (!json.has("cls") || json.get("cls").getAsInt() != 20) {
                return;
            }

            JsonObject data = json.getAsJsonObject("data");
            if (data == null || !data.has("match") || !data.getAsJsonObject("match").has("players")) {
                return;
            }

            JsonArray playersArray = data.getAsJsonObject("match").getAsJsonArray("players");
            JsonObject matchElement = data.getAsJsonObject("match");
            String map = matchElement.get("map").getAsString();
            String gameType = matchElement.get("game_type").getAsString();
            String diplomacy = matchElement.get("diplomacy").getAsString();

            JsonObject myPlayer = null;
            JsonObject opponent = null;

            // 2. Iterate through the players to find the target player and their opponent
            for (JsonElement playerElement : playersArray) {
                if (!playerElement.isJsonObject()) {
                    continue;
                }
                JsonObject playerObject = playerElement.getAsJsonObject();
                if (!playerObject.has("id")) {
                    continue;
                }
                long playerId = playerObject.get("id").getAsLong();
                if (playerId == this.targetPlayerId) {
                    myPlayer = playerObject;
                } else {
                    opponent = playerObject;
                }
            }

            // 3. If both players are found, print their details and close the connection

            if (myPlayer != null && opponent != null) {
                System.out.println("----------------------------------------------------");
                System.out.println("¡Partida encontrada para el ID: " + this.targetPlayerId + "!");
                System.out.println("-----------------------------------------------------");
                // Print match details
                printMatchDetails(map, gameType,diplomacy);
                // Print player data
                printPlayerData("Mi jugador", myPlayer);
                printPlayerData("Oponente", opponent);

                // Close the connection after processing the message
                this.close();
                // Release the latch to allow the main thread to continue
                closeLatch.countDown();
            }
        } catch (Exception e) {
            System.err.println("Error processing message: " + e.getMessage());

        }
    }

    private void printMatchDetails(String map, String gameType, String diplomacy) {
        System.out.println("Detalles de la partida:");
        System.out.println("Mapa: " + map);
        System.out.println("Tipo de juego: " + gameType);
        System.out.println("Diplomacia: " + diplomacy);
    }
    // Method to print player data
    private void printPlayerData(String title, JsonObject playerData) {
        System.out.println("----- " + title + " -----");
        System.out.println("ID: " + playerData.get("id").getAsLong());
        System.out.println("Nombre: " + playerData.get("name").getAsString());
        System.out.println("Pais: " + playerData.get("country_code").getAsString());
        System.out.println("Civilización: " + playerData.get("civilization").getAsString());
        System.out.println("Elo: " + playerData.get("mmr_rm_1v1").getAsInt());
        System.out.println("Equipo: " + playerData.get("team").getAsInt());


    }

    /**
     * This method allows the main thread to wait until the connection is closed.
     * This is a cleaner alternative to a hardcoded `Thread.sleep()`.
     */
    public void awaitConnectionTermination() {
        try {
            closeLatch.await(); // Espera indefinidamente hasta que el closeLatch se libere
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        System.out.println("Conexión cerrada: " + reason + " (código: " + code + ")");
        closeLatch.countDown(); // Libera el hilo principal en caso de que se cierre por alguna otra razón
    }

    @Override
    public void onError(Exception e) {
        System.err.println("An error occurred: " + e.getMessage());
    }
}
