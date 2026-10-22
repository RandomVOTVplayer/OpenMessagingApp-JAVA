package com.networking;
import com.backend.Data;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;

import com.libs.Logging.Logger;
import com.libs.ScreenLib;
import com.libs.UserKit;
import com.libs.IO;
import com.api.Menu;
import com.backend.ThreadController;
import com.backend.ThreadController.services;
import com.backend.RAM;

public class ConMan {
    public static enum HEADERS {
        HBT, // Heartbeat
        MSG, // User Messages
        DCON, // Disconnect
        UAV // "Request is invalid, try again later"
    }

    public static void PASC() { // Prepare And Start Connection. Also called PASCO (the O being the '()')
        //This is to be called prior to every connection attempt.
        if (UserKit.verifyAccount() == false) {
            Logger.log("networking/ConMan/openSocket", "ERROR", "Could not verify account.");
            return;
        }
        RAM.StdVars.currentMenu = "Pasco";
        Logger.log("ConMan/PASC", "INFO", "Preparing Connection Manager");
        ScreenLib.Clear();
        if ("none".equals(Data.STORE.targetInfo.ip)) {
            Logger.log("ConMan/PASC", "INFO", "No pre-existing connection detected. Preparing new connection.");
            Logger.log("ConMan/PASC", "INFO", ("Current targetInfo:\n"+"IP: "+Data.STORE.targetInfo.ip+"\nPort: "+Data.STORE.targetInfo.port+"\nIf the target is a Server: "+Data.STORE.targetInfo.server));
            System.out.println("It appears as there is no past connection. Please enter the following details:");
            IO.write("Please put in the IP of the target you wish to connect to (I.e 127.0.0.1): ");
            Data.STORE.targetInfo.ip = IO.read("return");
            Logger.log("networking/ConMan/PASC", "INFO", ("Set target IP to "+Data.STORE.targetInfo.ip));
            IO.write("Please enter the port of the client you wish to connect to (Press enter to set to default): ");
            if (!IO.read("return").equals(null)) {
                if (IO.read("return").equals("")) {
                    Data.STORE.targetInfo.port = 1773;
                } else {
                    Data.STORE.targetInfo.port = Integer.parseInt(IO.read("return"));
                }
                Logger.log("networking/ConMan/PASC", "INFO", ("Set target port as "+IO.read("return")));
            } else {
                Logger.log("networking/ConMan/PASC", "INFO", "Set target port as 1773");
                Data.STORE.targetInfo.port = 1773;
            }
            Logger.log("networking/ConMan/PASC", "INFO", ("New targetInfo:\n"+"IP: "+Data.STORE.targetInfo.ip+"\nPort: "+Data.STORE.targetInfo.port+"\nIf the target is a Server: "+Data.STORE.targetInfo.server));
        } else {
            Logger.log("networking/ConMan/PASC", "INFO", "Previous target found. Prompting user.");
            System.out.println("It appears that there are old connection information. Below are the following information:");
            System.out.println("IP: "+Data.STORE.targetInfo.ip+"\nPort: "+Data.STORE.targetInfo.port);
            IO.write("Do you wish to make the connection? (Y/N)");
            if (!"Y".equals(IO.read("return").toUpperCase())) {
                ScreenLib.Clear();
                Logger.log("ConMan/PASC", "INFO", "User-Requested reassignment of Target Info");
                Logger.log("ConMan/PASC", "INFO", ("Current targetInfo:\n"+"IP: "+Data.STORE.targetInfo.ip+"\nPort: "+Data.STORE.targetInfo.port+"\nIf the target is a Server: "+Data.STORE.targetInfo.server));
                System.out.println("Please enter the following details:");
                IO.write("Please put in the IP of the target you wish to connect to (I.e 127.0.0.1): ");
                Data.STORE.targetInfo.ip = IO.read("return");
                Logger.log("networking/ConMan/PASC", "INFO", ("Set target IP to "+Data.STORE.targetInfo.ip));
                IO.write("Please enter the port of the client you wish to connect to (Press enter to use default): ");
                if (!IO.read("return").equals("")) {
                    Data.STORE.targetInfo.port = Integer.parseInt(IO.read("return"));
                    Logger.log("networking/ConMan/PASC", "INFO", ("Set target port as "+IO.read("return")));
                } else {
                    Logger.log("networking/ConMan/PASC", "INFO", "Set target port as 1773");
                    Data.STORE.targetInfo.port = 1773;
                }
                Logger.log("networking/ConMan/PASC", "INFO", ("New targetInfo:\n"+"IP: "+Data.STORE.targetInfo.ip+"\nPort: "+Data.STORE.targetInfo.port+"\nIf the target is a Server: "+Data.STORE.targetInfo.server));
            }
        }
        Logger.log("networking/ConMan/method_PASC", "INFO", "Starting networked connection.");
        // figure out how you want to start a connection request
        SenderClientConnection();
    }
    public static int SenderClientConnection() { // connect to a server (or p2p)
        RAM.StdVars.currentMenu = "ClientConnection";
        BufferedReader text = null;
        String stringText = "";
        try {
            // Sending data and preparing DataOutputStream
            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Sending user data to server");
            Socket s = new Socket(Data.STORE.targetInfo.ip, Data.STORE.targetInfo.port);
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            out.writeUTF(Data.STORE.userData.username);
            out.writeUTF(Data.STORE.userData.uuid);
            out.flush();
            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Information sent");
            // Preparing DataInputStream in
            DataInputStream in = new DataInputStream(s.getInputStream());
            Data.STORE.incomingInformation.username = in.readUTF();
            Data.STORE.incomingInformation.uuid = in.readUTF();

            Thread receiver = new Thread(() -> {
                try {
                    while (true) {
                        String message = in.readUTF();
                        System.out.println("\n<"+Data.STORE.incomingInformation.username + ">: " + message);
                        if (message.equals("!end")) {
                            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Remote User has disconnected");
                            System.out.print("The Remove User has disconnected.");
                            break;
                        }
                    }
                } catch (IOException e) {
                    System.out.print("Ended Connection - " + e);
                }
            });
            receiver.start();
            text = new BufferedReader(new InputStreamReader(System.in));
            while (!stringText.equals("!end")) {// if the user does not type '!end'
                stringText = text.readLine();
                out.writeUTF(stringText);
            }
            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Closing Connection");
            s.close();
            
        }  catch (IOException e) {
            Logger.log("networking/ConMan/method_SenderClientConnect", "WARN", ""+e);
            return 1;
        }
        return 0;
    }
    public static int ReceiverClientConnection(Socket s) {
        RAM.StdVars.currentMenu = "ClientConnection";
        BufferedReader text = null;
        String stringText = "";
        try {
            // Prepare DataOutputStream
            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Sending user data to server");
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Information sent");
            // Prepare DataInputStream
            DataInputStream in = new DataInputStream(s.getInputStream());

            Thread receiver = new Thread(() -> {
                try {
                    // listens for incoming messages and prints them to the screen
                    while (true) {
                        String message = in.readUTF();
                        System.out.println("\n<"+Data.STORE.incomingInformation.username + ">:" + message);
                        if (message.equals("!end")) {
                            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Remote User has disconnected");
                            System.out.print("The Remote User has disconnected.");
                            break;
                        }
                    }
                } catch (IOException e) {
                    System.out.print("Ended Connection - " + e);
                }
            });
            receiver.start();
            text = new BufferedReader(new InputStreamReader(System.in));
            // listens for user input to send out to the client
            while (!stringText.equals("!end") ) { // if the user did not type '!end'
                stringText = text.readLine();
                out.writeUTF(stringText);
            }
            Logger.log("networking/ConMan/method_ClientConnection", "INFO", "Closing Connection");
            s.close();
            
        }  catch (IOException e) {
            Logger.log("networking/ConMan/method_SenderClientConnect", "WARN", ""+e);
            return 1;
        }
        RAM.VolVars.ConInProg = false;
        return 0;
    }
}
