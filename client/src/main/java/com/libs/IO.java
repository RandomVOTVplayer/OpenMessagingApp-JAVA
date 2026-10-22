package com.libs;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import com.libs.Logging.Logger;
import com.backend.RAM;

public class IO {
    public static volatile boolean interrupt = false;
    private static final BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
    private static int jokeCounter = 0;
    private static class Store {
    static volatile String input;
    }
    private static void drainInputBuffer() { //IO.write() fix seen here is attributed to PratikJoshi22 for helping investigate the cause and come up with a fix. See issue #4 for details on the problem.
        try {
            while(System.in.available() > 0) { // while the input buffer (in bytes) is greater than 0 (empty)
                System.in.read(); // consume a byte untill the buffer is empty (bassically what the while loop is trying to do)
            }
        } catch (IOException e) {
            Logger.log("libs/IO/drainBuffer", "ERROR", "Exception caught:\n" + e);
        }
    }

    public static void write(String ask) {
        System.out.print(ask);
        drainInputBuffer();
        Store.input = readLineInterruptible();
    }

    public static String read(String type) {
        if (interrupt) {
            return "-1";
        }
        if ("out".equals(type)) {
            if (Store.input != null) {
                System.out.println(Store.input);
            } else {
                Logger.log("libs/IO/read", "FATAL", "Store.input returned null");
                throw new RuntimeException("Store.input returned null");
            }
            return "";
        } else if ("return".equals(type)) {
            if (Store.input != null) {
                return Store.input;
            } else {
                Logger.log("libs/IO/read", "FATAL", "Store.input returned null");
                throw new RuntimeException("Store.input returned null");
            }
        }
        Logger.log("libs/IO/read", "FATAL", "Make sure that 'out' and 'return' are lowercase - IO.java: Line 50");
        return "Make sure that 'out' and 'return' are lowercase - IO.java: Line 50";
    }

    private static String readLineInterruptible() {
        try {
            while (true) {
                // If IO.interrupt is set, abort and return null
                if (interrupt) {
                    Logger.log("libs/IO/readLineInterruptible", "INFO", "Interrupted reading of the line");
                    return "-1";
                }
                if (in.ready()) {
                    String line = in.readLine();
                    return line;
                }
                if (!RAM.StdVars.noFluff) {
                    try {
                        jokeCounter = jokeCounter + 1; // fun fact: it takes about 25 seconds for this counter to reach 500
                        if (jokeCounter >= 500) {
                            Logger.log("libs/IO", "JOKE", "sleepy time :)");
                            jokeCounter = 0;
                        }
                            Thread.sleep(50); // small sleep to avoid busy wait
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return null; // may need to change to "-1" if issues are happening
                    }
                }
            }
        } catch (IOException e) {
            Logger.log("libs/IO/readLineInterruptible", "FATAL", "IO error reading input\n"+e);
            throw new RuntimeException("I/O error reading input", e);
        }
    }
}
