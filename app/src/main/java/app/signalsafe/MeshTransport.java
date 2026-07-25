package app.signalsafe;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.le.AdvertiseCallback;
import android.bluetooth.le.AdvertiseData;
import android.bluetooth.le.AdvertiseSettings;
import android.bluetooth.le.BluetoothLeAdvertiser;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.os.Handler;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A deliberately small, serverless BLE broadcast mesh.
 *
 * Packets are public, unencrypted adverts: version, sender id, hop count, text.
 * It is useful for prototyping nearby check-ins only; do not send private or
 * life-critical information until encryption, identities, abuse controls and
 * battery/field testing have been added.
 */
public final class MeshTransport {
  public interface Listener { void onStatus(String value); void onMessage(String sender, String text, int hops); }
  // 0xFFFF is Bluetooth SIG's internal-use manufacturer identifier. It is
  // acceptable for a private prototype, but a public release needs an
  // assigned manufacturer ID or a registered service UUID with a smaller packet.
  private static final int PROTOTYPE_MANUFACTURER_ID = 0xFFFF;
  private static final int PACKET_SIZE = 18, TEXT_SIZE = 12, RELAY_HOPS = 2;
  private final BluetoothAdapter adapter;
  private final Handler handler = new Handler();
  private final Set<String> seen = new HashSet<>();
  private BluetoothLeScanner scanner;
  private BluetoothLeAdvertiser advertiser;
  private ScanCallback scanCallback;
  private AdvertiseCallback advertisingCallback;
  private Listener listener;
  private boolean running;

  public MeshTransport(Context context) { adapter = BluetoothAdapter.getDefaultAdapter(); }
  public boolean canRun() { return adapter != null && adapter.isEnabled() && adapter.isMultipleAdvertisementSupported(); }

  public void start(Listener value) {
    listener = value;
    if (!canRun()) { status("Bluetooth advertising is not available on this phone."); return; }
    scanner = adapter.getBluetoothLeScanner(); advertiser = adapter.getBluetoothLeAdvertiser();
    if (scanner == null || advertiser == null) { status("Bluetooth LE is unavailable."); return; }
    ScanFilter filter = new ScanFilter.Builder().setManufacturerData(PROTOTYPE_MANUFACTURER_ID, new byte[]{1}, new byte[]{(byte) 0xff}).build();
    ScanSettings settings = new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
    scanCallback = new ScanCallback() {
      @Override public void onScanResult(int type, ScanResult result) { receive(result); }
      @Override public void onScanFailed(int error) { status("Mesh scan failed (" + error + ")."); }
    };
    scanner.startScan(Arrays.asList(filter), settings, scanCallback);
    running = true;
    status("Nearby mesh is listening.");
  }

  public void stop() {
    running = false;
    if (scanner != null && scanCallback != null) scanner.stopScan(scanCallback);
    if (advertiser != null && advertisingCallback != null) advertiser.stopAdvertising(advertisingCallback);
    status("Nearby mesh stopped.");
  }

  public void send(String text) {
    if (!running) { status("Start the nearby mesh first."); return; }
    byte[] packet = packet((int)(System.currentTimeMillis() & 0xffff), RELAY_HOPS, text);
    seen.add(key(packet)); advertise(packet);
    status("Broadcasting to nearby SignalSafe phones…");
  }

  private byte[] packet(int sender, int ttl, String text) {
    byte[] output = new byte[PACKET_SIZE]; output[0] = 1;
    output[1] = (byte)(sender >> 8); output[2] = (byte)sender; output[3] = (byte)ttl;
    byte[] message = text.trim().getBytes(StandardCharsets.UTF_8);
    System.arraycopy(message, 0, output, 4, Math.min(TEXT_SIZE, message.length));
    return output;
  }
  private void receive(ScanResult result) {
    ScanRecord record = result.getScanRecord(); if (record == null) return;
    byte[] bytes = record.getManufacturerSpecificData(PROTOTYPE_MANUFACTURER_ID); if (bytes == null || bytes.length < 4 || bytes[0] != 1) return;
    String id = key(bytes); if (!seen.add(id)) return;
    int sender = ((bytes[1] & 255) << 8) | (bytes[2] & 255), ttl = bytes[3] & 255;
    String message = new String(bytes, 4, Math.min(TEXT_SIZE, bytes.length - 4), StandardCharsets.UTF_8).replace("\u0000", "").trim();
    if (message.isEmpty()) return;
    if (listener != null) listener.onMessage(String.format("%04X", sender), message, RELAY_HOPS - ttl);
    if (ttl > 0 && running) { bytes[3] = (byte)(ttl - 1); handler.postDelayed(() -> advertise(bytes), 350); }
  }
  private void advertise(byte[] bytes) {
    if (advertiser == null) return;
    if (advertisingCallback != null) advertiser.stopAdvertising(advertisingCallback);
    AdvertiseSettings settings = new AdvertiseSettings.Builder().setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY).setConnectable(false).setTimeout(7000).build();
    // Manufacturer data uses 22 bytes here (18-byte payload + 4-byte BLE AD
    // header), safely below the 31-byte legacy advertising limit.
    AdvertiseData data = new AdvertiseData.Builder().addManufacturerData(PROTOTYPE_MANUFACTURER_ID, bytes).setIncludeDeviceName(false).build();
    advertisingCallback = new AdvertiseCallback() { @Override public void onStartFailure(int error) { status("Broadcast failed (" + error + ")."); } };
    advertiser.startAdvertising(settings, data, advertisingCallback);
  }
  private String key(byte[] bytes) { return Arrays.toString(bytes); }
  private void status(String value) { if (listener != null) listener.onStatus(value); }
}
