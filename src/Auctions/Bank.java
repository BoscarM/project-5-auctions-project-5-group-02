package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;

public class Bank {

    //Maps for tracking balances, String holds the account number ie. 'Client 1'
    //                           Double holds the dollar amount
    private static HashMap<String , Double> accounts = new HashMap<>();
    private static HashMap<String , Double> blockedFunds = new HashMap<>();


    public static void main (String[] args) throws IOException{
        //Init the Bank with a Port Number when running in the terminal
        int portNumber = Integer.parseInt(args[0]);
        ServerSocket serverSocket = new ServerSocket(portNumber);
        System.out.println("Bank Server has Started...");


        //Look for Client's Joining the server, accept them and Handle Type
        while (true){
            Socket clientSocket = serverSocket.accept();
            new Thread(new ClientHandler(clientSocket)).start();
        }
    }


    /*Inner Class for handling the Client Initialization*/
    private static class ClientHandler implements Runnable{
        private Socket clientSocket;

        //Constructor for assigning the Client to the Socket
        public ClientHandler(Socket clientSocket){ this.clientSocket = clientSocket; }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                 PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {

                String request;
                while ((request = in.readLine()) != null) {
                    String[] parts = request.split(" ");
                    String command = parts[0];
                    switch (command) {
                        //Handle Actions from the Clients. See Command Protocol
                        //Need to make Specific Protocol for handling all IN/OUT requests
                        /*
                        * CREATE_ACCOUNT
                        * TRANSFER_FUNDS
                        * BLOCK_FUNDS
                        * UNBLOCK_FUNDS
                        * */
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}