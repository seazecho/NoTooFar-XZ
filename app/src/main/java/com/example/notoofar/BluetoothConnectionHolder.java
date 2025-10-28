package com.example.notoofar;

import android.bluetooth.BluetoothSocket;

public class BluetoothConnectionHolder {
    private static BluetoothSocket socket;

    public static void setSocket(BluetoothSocket s) {
        socket = s;
    }

    public static BluetoothSocket getSocket() {
        return socket;
    }

    public static void clear() {
        socket = null;
    }
}
