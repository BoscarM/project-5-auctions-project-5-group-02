package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;
import java.util.concurrent.ConcurrentHashMap;

public class Bank {

    //Maps for tracking balances, String holds the account number ie. 'Client 1'
    //                           Double holds the dollar amount
    private ConcurrentHashMap<String , Double> accounts = new ConcurrentHashMap<>();
    private ConcurrentHashMap<String , Double> blockedFunds = new ConcurrentHashMap<>();


    public static void main (String[] args) throws IOException{
        int portNumber = 5678;
        Bank bank = new Bank();
        bank.startServer(portNumber);
    }

    private void startServer(int portNumber) throws IOException {
        ServerSocket serverSocket = new ServerSocket(portNumber);
        System.out.println("Bank is running on port " + portNumber);

        while (true){
            Socket clientSocket = serverSocket.accept();
            new Thread(new BankHandler(clientSocket,this)).start();
        }
    }

    public synchronized String createAccount(String accountName, double balance){
        if (accounts.containsKey(accountName)) return "ERROR: Account already exists!";

        accounts.put(accountName, balance);
        return "Account created for " + accountName + " with balance " + balance;
    }

    public synchronized String blockFunds(String accountName, double balance){
        if (!accounts.containsKey(accountName)) return "ERROR: Account DNE";
        if (accounts.get(accountName) < balance) return "ERROR: Insufficient Funds";

        accounts.put(accountName, accounts.get(accountName) - balance);
        blockedFunds.put(accountName, blockedFunds.getOrDefault(accountName, 0.0) + balance);
        return "Funds blocked for " + accountName + ", Curr Balance " + balance;
    }


    /*Inner Class for handling the Bank Initialization as a thread*/
    private static class BankHandler implements Runnable{
        private Socket clientSocket;
        private Bank bank;

        //Constructor for assigning the Client to the Socket
        public BankHandler(Socket clientSocket, Bank bank){
            this.clientSocket = clientSocket;
            this.bank = bank;
        }

        @Override
        public void run() {
            //Try Statement Inits the Input/Output Streams
            try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                 PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {

                String request;
                while ((request = in.readLine()) != null) {
                    String[] actions = request.split(" ");
                    String command = actions[0];
                    String response = "";
                    switch (command) {
                        case "CREATE_ACCOUNT" -> {
                            response = bank.createAccount(actions[1], Double.parseDouble(actions[2]));
                        }
                        /*MAKE OTHER CASES*/
                    }
                    out.println(response);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}