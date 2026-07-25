# Direct Meshtastic / LoRa messaging

SignalSafe now binds to the published Meshtastic Android IMeshService API. It can send broadcast text packets and show received text packets in **Settings > Meshtastic radio**.

## What each person needs

1. An Android phone with SignalSafe installed.
2. A compatible Meshtastic LoRa radio for that person.
3. The official Meshtastic Android app installed on that phone.

## One-time radio setup

1. Pair the physical radio to the official Meshtastic app by Bluetooth.
2. Complete its normal region, frequency and channel setup in that app.
3. Configure every radio that should communicate on the same Meshtastic channel.
4. Open SignalSafe > **Settings > Meshtastic radio > Connect radio**.

After that, messages are written and read in SignalSafe. The official Meshtastic app remains responsible for the physical Bluetooth connection and radio configuration; SignalSafe uses its supported local service to route packets over the paired radio.

## Important limits

- This feature has no mobile-data or SMS cost, but every participant needs compatible LoRa hardware and radio range/relay coverage.
- It sends a public-channel broadcast by default. Do not send sensitive data until you have configured a private Meshtastic channel.
- SignalSafe receives packets while its Meshtastic screen is open. Background delivery should be added only after real-device field testing.
