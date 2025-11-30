package server;

import java.io.*;
import java.net.*;
import java.sql.Date;
import org.json.JSONObject;

public class Server_TCP {
    public static final int PORT_PAR_DEFAULT = 8080;

    public static void main(String[] args) {

        int port = PORT_PAR_DEFAULT;

        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
                System.out.println("Utilisation du port: " + port);
            } catch (NumberFormatException e) {
                System.err.println("Port invalide, utilisation du port par défaut: " + PORT_PAR_DEFAULT);
                port = PORT_PAR_DEFAULT;
            }
        } else {
            System.out.println("Aucun port spécifié, utilisation du port par défaut: " + port);
        }

        try (ServerSocket serveur = new ServerSocket(port)) {

            System.out.println("Serveur en attente sur le port " + port + "...");

            DatabaseServer db = new DatabaseServer();
            db.connectToDatabase();

            Socket client = serveur.accept();
            System.out.println("Client connecté");

            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);

            String message;

            while ((message = in.readLine()) != null) {

                JSONObject req = new JSONObject(message);
                JSONObject rep = new JSONObject();

                String type = req.optString("type");

                switch (type) {

                    case "countClients":
                        db.countClientsAvecReservation();
                        rep.put("status", "ok");
                        rep.put("message", "count effectué");
                        break;

                    case "updateReservation":
                        int idRes = req.getInt("id");
                        String statut = req.getString("statut");
                        db.updateStatutReservation(idRes, statut);
                        rep.put("status", "ok");
                        rep.put("message", "update effectué");
                        break;

                    case "insertFacture":
                        Date dateEmission = Date.valueOf(req.getString("date_emission"));
                        double montantTotal = req.getDouble("montant_total");
                        double tva = req.getDouble("tva");
                        String statutPaiement = req.getString("statut_paiement");
                        int idReservation = req.getInt("id_reservation");
                        int idPaiement = req.getInt("id_paiement");

                        db.insertFacture(
                            dateEmission,
                            montantTotal,
                            tva,
                            statutPaiement,
                            idReservation,
                            idPaiement
                        );

                        rep.put("status", "ok");
                        rep.put("message", "facture insérée");
                        break;

                    case "deleteChambre":
                        int idChambre = req.getInt("id_chambre");
                        db.deleteChambreAvecReservations(idChambre);
                        rep.put("status", "ok");
                        rep.put("message", "suppression effectuée");
                        break;

                    case "BYE":
                        rep.put("status", "bye");
                        rep.put("message", "Déconnexion client");
                        out.println(rep.toString());
                        client.close();
                        db.closeConnection();
                        return;

                    default:
                        rep.put("status", "error");
                        rep.put("message", "type inconnu : " + type);
                        break;
                }

                out.println(rep.toString());
            }

            client.close();
            db.closeConnection();

        } catch (Exception e) {
            System.err.println("Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }
}