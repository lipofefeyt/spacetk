#!/usr/bin/env bash
# Starts everything a phone test needs: YAMCS, the opensvf B-dot demo and a TCP forwarder.
# Ctrl+C stops all three. YAMCS runs from a temporary copy of the opensvf config, so the
# opensvf checkout is not modified. Extra arguments are passed to demo_yamcs.py.
#
# Environment (all optional):
#   OPENSVF_DIR   opensvf checkout              (default: ~/workspace/opensvf)
#   OBSW_SIM      flight software binary        (default: $OPENSVF_DIR/bin/obsw_sim)
#   PYTHON        interpreter with opensvf deps (default: python3)
#   PORT          forwarder port                (default: 18090)
set -euo pipefail

HERE=$(cd "$(dirname "$0")" && pwd)
OPENSVF_DIR=${OPENSVF_DIR:-$HOME/workspace/opensvf}
OBSW_SIM=${OBSW_SIM:-$OPENSVF_DIR/bin/obsw_sim}
PYTHON=${PYTHON:-python3}
PORT=${PORT:-18090}
YAMCS_VERSION=5.12.6

die() { echo "error: $*" >&2; exit 1; }
listening() { ss -ltnH "sport = :$1" | grep -q .; }

[ -f "$OPENSVF_DIR/scripts/demo_yamcs.py" ] || die "no opensvf checkout at $OPENSVF_DIR (set OPENSVF_DIR)"
[ -x "$OBSW_SIM" ] || die "no obsw_sim at $OBSW_SIM (build it with opensvf's scripts/build_obsw_sim.sh)"
command -v java >/dev/null || die "Java is required to run YAMCS"
# The checkout's own source comes first, ahead of any older installed opensvf.
export PYTHONPATH="$OPENSVF_DIR/src${PYTHONPATH:+:$PYTHONPATH}"
export PYTHONDONTWRITEBYTECODE=1
"$PYTHON" -c 'import sgp4' 2>/dev/null || die "sgp4 is missing: $PYTHON -m pip install 'sgp4>=2.21'"
"$PYTHON" -c 'import cyclonedds' 2>/dev/null || die "cyclonedds is missing: install opensvf's dependencies"
for port in 8090 "$PORT"; do
    if listening "$port"; then die "port $port is already in use; stop that process first"; fi
done

# The same release opensvf's scripts/start-yamcs.sh downloads.
YAMCSD=$(find /opt/yamcs /tmp/yamcs -name yamcsd 2>/dev/null | head -1 || true)
if [ -z "$YAMCSD" ]; then
    echo "Downloading YAMCS $YAMCS_VERSION to /tmp/yamcs ..."
    mkdir -p /tmp/yamcs
    curl -fsSL "https://github.com/yamcs/yamcs/releases/download/yamcs-$YAMCS_VERSION/yamcs-$YAMCS_VERSION-linux-x86_64.tar.gz" \
        | tar -xz -C /tmp/yamcs --strip-components=1
    YAMCSD=/tmp/yamcs/bin/yamcsd
fi

WORK=$(mktemp -d /tmp/spacetk-sim.XXXXXX)
YAMCS_PID="" DEMO_PID="" FORWARD_PID=""
cleanup() {
    trap - EXIT INT TERM
    echo "Stopping..."
    [ -n "$FORWARD_PID" ] && kill "$FORWARD_PID" 2>/dev/null || true
    # The demo leads its own process group, which also holds obsw_sim.
    [ -n "$DEMO_PID" ] && kill -- "-$DEMO_PID" 2>/dev/null || true
    [ -n "$YAMCS_PID" ] && kill "$YAMCS_PID" 2>/dev/null || true
    wait 2>/dev/null || true
    echo "Logs are in $WORK"
}
trap cleanup EXIT
trap 'exit 0' INT TERM

cp -r "$OPENSVF_DIR/yamcs" "$WORK/yamcs"
(cd "$OPENSVF_DIR" && "$PYTHON" tools/generate_xtce.py > "$WORK/yamcs/mdb/opensvf.xml")
sed -i "s|spec: \".*yamcs/mdb/opensvf.xml\"|spec: \"$WORK/yamcs/mdb/opensvf.xml\"|" \
    "$WORK/yamcs/etc/yamcs.opensvf.yaml"
rm -f /tmp/yamcs-data/_global.rdb/LOCK /tmp/yamcs-data/opensvf.rdb/LOCK

echo "Starting YAMCS..."
"$YAMCSD" --etc-dir "$WORK/yamcs/etc" --cache-dir "$WORK/cache" > "$WORK/yamcs.log" 2>&1 &
YAMCS_PID=$!
for attempt in $(seq 1 60); do
    curl -sf -o /dev/null http://127.0.0.1:8090/api/ && break
    kill -0 "$YAMCS_PID" 2>/dev/null || die "YAMCS exited; see $WORK/yamcs.log"
    [ "$attempt" -lt 60 ] || die "YAMCS did not answer within 60 s; see $WORK/yamcs.log"
    sleep 1
done

echo "Starting the demo simulation..."
(cd "$OPENSVF_DIR" && PYTHONUNBUFFERED=1 exec setsid "$PYTHON" scripts/demo_yamcs.py \
    --obsw-sim "$OBSW_SIM" "$@") > "$WORK/demo.log" 2>&1 &
DEMO_PID=$!

"$PYTHON" "$HERE/forward.py" --listen-port "$PORT" &
FORWARD_PID=$!
sleep 3
kill -0 "$DEMO_PID" 2>/dev/null || { tail -n 15 "$WORK/demo.log" >&2; die "the demo exited"; }
kill -0 "$FORWARD_PID" 2>/dev/null || die "the forwarder exited"

cat <<EOF

Ready. For a phone on USB, in Windows PowerShell:
    adb reverse tcp:8090 tcp:$PORT
then connect the app to host 127.0.0.1, port 8090. For Wi-Fi, see $HERE/README.md.
Press Ctrl+C to stop.
EOF

# Stop everything as soon as any one of the three exits (the demo ends after an hour by default).
wait -n "$YAMCS_PID" "$DEMO_PID" "$FORWARD_PID" || true
echo "One of the processes exited."
