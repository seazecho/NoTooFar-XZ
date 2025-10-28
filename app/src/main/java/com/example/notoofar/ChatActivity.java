package com.example.notoofar;

import android.bluetooth.BluetoothSocket;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class ChatActivity extends AppCompatActivity {

    private BluetoothSocket socket;
    private ConnectedThread connectedThread;
    private Handler handler;

    private RecyclerView chatRecyclerView;
    private EditText messageInput;
    private ImageButton sendButton;
    private ChatAdapter chatAdapter;
    private ArrayList<ChatMessage> messages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        messageInput = findViewById(R.id.messageInput);
        sendButton = findViewById(R.id.sendButton);

        messages = new ArrayList<>();
        chatAdapter = new ChatAdapter(messages);
        chatRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatRecyclerView.setAdapter(chatAdapter);

        handler = new Handler(Looper.getMainLooper());
        socket = BluetoothConnectionHolder.getSocket();

        if (socket == null) {
            Toast.makeText(this, "No active connection", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        connectedThread = new ConnectedThread(socket);
        connectedThread.start();

        sendButton.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {
        String message = messageInput.getText().toString().trim();
        if (message.isEmpty()) return;

        connectedThread.write(message.getBytes(StandardCharsets.UTF_8));
        addMessage(new ChatMessage(message, true));
        messageInput.setText("");
    }

    private void addMessage(ChatMessage msg) {
        handler.post(() -> {
            messages.add(msg);
            chatAdapter.notifyItemInserted(messages.size() - 1);
            chatRecyclerView.smoothScrollToPosition(messages.size() - 1);
        });
    }

    private class ConnectedThread extends Thread {
        private final InputStream in;
        private final OutputStream out;

        ConnectedThread(BluetoothSocket socket) {
            InputStream tmpIn = null;
            OutputStream tmpOut = null;
            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException e) { e.printStackTrace(); }
            in = tmpIn;
            out = tmpOut;
        }

        public void run() {
            byte[] buffer = new byte[1024];
            int bytes;
            while (true) {
                try {
                    bytes = in.read(buffer);
                    if (bytes > 0) {
                        String msg = new String(buffer, 0, bytes, StandardCharsets.UTF_8);
                        addMessage(new ChatMessage(msg, false));
                    }
                } catch (IOException e) {
                    addMessage(new ChatMessage("Connection lost", false));
                    break;
                }
            }
        }

        void write(byte[] bytes) {
            try { out.write(bytes); }
            catch (IOException e) {
                addMessage(new ChatMessage("Send failed", false));
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (socket != null) socket.close();
            BluetoothConnectionHolder.clear();
        } catch (IOException ignored) {}
    }
}
