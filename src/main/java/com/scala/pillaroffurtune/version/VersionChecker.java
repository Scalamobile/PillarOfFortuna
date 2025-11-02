package com.scala.pillaroffurtune.version;

import org.bukkit.entity.Player;
import org.bukkit.Bukkit;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.bukkit.Bukkit.*;

public class VersionChecker {
    public class needUpdate {
        public boolean needUpdate;

    }


    public static void checkVersion() {
        try {

            HttpClient client = HttpClient.newHttpClient();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://gist.githubusercontent.com/Scalamobile/05ac717edf0c602ad8f23f275abe7218/raw/f0e932218bc06d2bea0111e516ae006744b04350/gistfile1.txt"))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (!response.body().equals("1.0.0")) {
                getLogger().warning("[PillarOfFortune] Update available! Install it from: https://modrinth.com/plugin/pillaroffortune");
            } else {
                getLogger().info("[PillarOfFortune] No update avaiable!");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}