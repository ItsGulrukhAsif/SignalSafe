package app.signalsafe;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import android.os.RemoteException;

import org.meshtastic.core.api.MeshtasticIntent;
import org.meshtastic.core.model.DataPacket;
import org.meshtastic.core.service.IMeshService;

/**
 * Uses Meshtastic Android's published service API. A radio must first be paired
 * to the Meshtastic Android app; this class then sends/receives from SignalSafe.
 */
public final class MeshtasticTransport {
    public interface Listener {
        void onStatus(String text);
        void onMessage(String from, String body, int hops);
    }

    private static final String MESHTASTIC_PACKAGE = "com.geeksville.mesh";
    private static final String SERVICE_ACTION = "com.geeksville.mesh.Service";
    // Meshtastic's stable port number for a normal text message packet.
    private static final int TEXT_MESSAGE_PORT = 1;
    private final Context context;
    private final Listener listener;
    private IMeshService service;
    private boolean bound;
    private boolean receiverRegistered;

    public MeshtasticTransport(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context ignored, Intent intent) {
            String action = intent.getAction();
            if (MeshtasticIntent.ACTION_MESH_CONNECTED.equals(action)) {
                listener.onStatus("RADIO CONNECTED");
                return;
            }
            if (MeshtasticIntent.ACTION_MESH_DISCONNECTED.equals(action)) {
                listener.onStatus("RADIO DISCONNECTED");
                return;
            }
            if (!MeshtasticIntent.ACTION_RECEIVED_TEXT_MESSAGE_APP.equals(action)) return;
            DataPacket packet = (DataPacket) intent.getParcelableExtra(MeshtasticIntent.EXTRA_PAYLOAD);
            if (packet == null) return;
            String text = packet.getText();
            if (text == null || text.trim().isEmpty()) return;
            String from = packet.getFrom();
            listener.onMessage(from == null || from.isEmpty() ? "Meshtastic node" : from, text, packet.getHopsAway());
        }
    };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            service = IMeshService.Stub.asInterface(binder);
            try {
                service.subscribeReceiver(context.getPackageName(), MeshtasticIntent.ACTION_RECEIVED_TEXT_MESSAGE_APP);
                service.subscribeReceiver(context.getPackageName(), MeshtasticIntent.ACTION_MESH_CONNECTED);
                service.subscribeReceiver(context.getPackageName(), MeshtasticIntent.ACTION_MESH_DISCONNECTED);
                String state = service.connectionState();
                listener.onStatus(state == null || state.isEmpty() ? "CONNECTED TO MESHTASTIC" : state.toUpperCase());
            } catch (RemoteException error) {
                listener.onStatus("MESHTASTIC SERVICE ERROR");
            }
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            service = null;
            listener.onStatus("MESHTASTIC SERVICE DISCONNECTED");
        }
    };

    public boolean start() {
        if (!isMeshtasticInstalled()) {
            listener.onStatus("INSTALL MESHTASTIC APP FIRST");
            return false;
        }
        registerReceiver();
        Intent intent = new Intent(SERVICE_ACTION);
        intent.setPackage(MESHTASTIC_PACKAGE);
        try {
            bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE);
            listener.onStatus(bound ? "CONNECTING TO RADIO…" : "MESHTASTIC SERVICE UNAVAILABLE");
            return bound;
        } catch (SecurityException error) {
            listener.onStatus("MESHTASTIC CONNECTION NOT ALLOWED");
            return false;
        }
    }

    public void sendBroadcast(String text) {
        if (service == null) {
            listener.onStatus("CONNECT THE RADIO FIRST");
            return;
        }
        if (text == null || text.trim().isEmpty()) return;
        try {
            DataPacket packet = new DataPacket(
                    DataPacket.ID_BROADCAST,
                    TEXT_MESSAGE_PORT,
                    text.trim(),
                    null
            );
            packet.setWantAck(true);
            service.send(packet);
            listener.onStatus("SENT TO LORA MESH");
        } catch (RemoteException error) {
            listener.onStatus("MESSAGE COULD NOT BE SENT");
        }
    }

    public void stop() {
        if (bound) {
            context.unbindService(connection);
            bound = false;
        }
        service = null;
        if (receiverRegistered) {
            context.unregisterReceiver(receiver);
            receiverRegistered = false;
        }
    }

    private boolean isMeshtasticInstalled() {
        try {
            context.getPackageManager().getPackageInfo(MESHTASTIC_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException ignored) {
            return false;
        }
    }

    private void registerReceiver() {
        if (receiverRegistered) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(MeshtasticIntent.ACTION_RECEIVED_TEXT_MESSAGE_APP);
        filter.addAction(MeshtasticIntent.ACTION_MESH_CONNECTED);
        filter.addAction(MeshtasticIntent.ACTION_MESH_DISCONNECTED);
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            context.registerReceiver(receiver, filter);
        }
        receiverRegistered = true;
    }
}
