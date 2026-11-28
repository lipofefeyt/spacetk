# Testing SpaceTK on a phone

For a Windows PC with the simulation running in WSL.

## 1. Start the simulation (WSL)

```bash
bash tools/phone-test/start-sim.sh
```

This starts YAMCS, opensvf's `demo_yamcs.py` and a forwarder on port 18090. It needs an opensvf
checkout (`OPENSVF_DIR`), its `obsw_sim` binary, Java, and opensvf's Python dependencies plus
`sgp4`. Windows should now answer:

```powershell
curl.exe http://127.0.0.1:18090/api/
```

## 2a. USB cable

No admin rights or firewall changes, and nothing is exposed to the network.

1. On the phone, tap **Build number** seven times, enable **USB debugging**, plug it in and accept
   the prompt.
2. In PowerShell (`adb` is in `%LOCALAPPDATA%\Android\Sdk\platform-tools`):
   ```powershell
   adb reverse tcp:8090 tcp:18090
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```
   Pressing **Run** in Android Studio also installs the app.
3. In the app, connect to host `127.0.0.1`, port `8090`.

Repeat `adb reverse` after replugging the cable. If `adb devices` lists nothing, try a cable
that carries data, or use Wireless debugging.

## 2b. Wireless debugging (Android 11 or later)

The same tunnel as USB, without the cable. The phone and PC must be on the same Wi-Fi.

1. On the phone, open **Developer options > Wireless debugging** and turn it on.
2. The first time only, tap **Pair device with pairing code** and, in PowerShell, run
   `adb pair IP:PORT` with the address it shows, then enter the code.
3. If `adb devices` does not list the phone, run `adb connect IP:PORT` with the address on the
   main Wireless debugging screen. It differs from the pairing address.
4. Tunnel and install:
   ```powershell
   adb reverse tcp:8090 tcp:18090
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```
5. In the app, connect to host `127.0.0.1`, port `8090`.

Repeat `adb reverse` if the connection drops, and turn Wireless debugging off when you are done.
If `adb` reports more than one device, choose one with `adb -s SERIAL ...`.

## 2c. Wi-Fi without adb

> The demo has **no authentication**: anyone who can reach the port can send commands. Use a home
> network only, and remove both rules afterwards.

Find the PC's Wi-Fi address with `ipconfig`, then, in an **Administrator** PowerShell, replacing
`PC_IP` with it:

```powershell
netsh interface portproxy add v4tov4 listenaddress=PC_IP listenport=18090 connectaddress=127.0.0.1 connectport=18090
New-NetFirewallRule -DisplayName "SpaceTK YAMCS" -Direction Inbound -Protocol TCP -LocalPort 18090 -RemoteAddress LocalSubnet -Action Allow
```

On a phone on the same network, open `http://PC_IP:18090` in the browser first. Then connect the
app to host `PC_IP`, port `18090`. On Android 17 or later the app asks for the **Nearby devices**
permission; allow it.

Afterwards:

```powershell
netsh interface portproxy delete v4tov4 listenaddress=PC_IP listenport=18090
Remove-NetFirewallRule -DisplayName "SpaceTK YAMCS"
```

## What to check

- Connect: the header shows the parameter and command counts.
- The dipole chart updates live.
- Ping and Get `bdot_gain` are sent. Set `bdot_gain` is currently rejected by the flight software.
- Dark mode, and the keyboard not covering the fields.
- Rotating the phone: the connection, chart and command log stay.
- Closing and reopening the app: the host and port are filled in.
- Screen off and on, and turning the link off (the status may stay "Live").
