#!/usr/bin/env bash
# Builds StreamHog and installs (or upgrades) it as a systemd service behind nginx.
# Supports Arch, Debian/Ubuntu, Fedora/RHEL and openSUSE (for installing nginx); other distros work if nginx
# is already installed.
#
# Usage: deploy/install.sh                     build + install/upgrade
#        SKIP_BUILD=1 deploy/install.sh        install already-built artifacts
#        SKIP_BACKUP=1 deploy/install.sh       upgrade without backing up the database first
#
# Settings (environment variables). They are saved to /etc/streamhog/install.env and reused on the next run,
# so upgrades only need `deploy/install.sh`. A variable set on the command line overrides the saved value.
#   DEST        install directory (jar, client, data/)        default /srv/streamhog
#   HTTP_PORT   port nginx listens on                         default 8090
#   API_PORT    backend port (bound to 127.0.0.1)             default 8091
#   MEDIA_DIRS  space-separated media folders the service may write to (subtitle downloads), e.g.
#               "/mnt/movies /mnt/tv". Read access needs no entry here, only file permissions.
#   JAVA        java 21+ binary for the service               default: auto-detected
#   JAVA_OPTS   JVM options                                   default -Xmx1g
#
# Example: MEDIA_DIRS="/mnt/media" HTTP_PORT=80 deploy/install.sh
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
CONF=/etc/streamhog/install.env
SETTINGS=(DEST HTTP_PORT API_PORT MEDIA_DIRS JAVA JAVA_OPTS)

SUDO=""
[[ $EUID -ne 0 ]] && SUDO=sudo

die() { echo "error: $*" >&2; exit 1; }

# Saved settings fill in whatever is not set in the environment
if [[ -r "$CONF" ]]; then
    while IFS='=' read -r key value; do
        [[ " ${SETTINGS[*]} " == *" $key "* && -z "${!key+x}" ]] && printf -v "$key" '%s' "$value"
    done < "$CONF"
fi
DEST="${DEST:-/srv/streamhog}"
DEST="${DEST%/}"
HTTP_PORT="${HTTP_PORT:-8090}"
API_PORT="${API_PORT:-8091}"
MEDIA_DIRS="${MEDIA_DIRS:-}"
JAVA_OPTS="${JAVA_OPTS:--Xmx1g}"

[[ "$DEST" == /* ]] || die "DEST must be an absolute path"
[[ "$DEST" != /home/* ]] || die "DEST can't be under /home (the service runs with ProtectHome=read-only)"
[[ "$HTTP_PORT" =~ ^[0-9]+$ && "$API_PORT" =~ ^[0-9]+$ ]] || die "HTTP_PORT and API_PORT must be numbers"
[[ "$HTTP_PORT" != "$API_PORT" ]] || die "HTTP_PORT and API_PORT must differ"

java_version() {
    "$1" -XshowSettings:properties -version 2>&1 | awk -F' = ' '/java.specification.version/ { print $2 }'
}

find_java() {
    local candidate version
    for candidate in "${JAVA_HOME:+$JAVA_HOME/bin/java}" "$(command -v java || true)" /usr/lib/jvm/*/bin/java; do
        [[ -n "$candidate" && -x "$candidate" ]] || continue
        version="$(java_version "$candidate")"
        if [[ -n "$version" ]] && (( ${version%%.*} >= 21 )); then
            echo "$candidate"
            return
        fi
    done
    return 1
}

if [[ -n "${JAVA:-}" ]]; then
    [[ -x "$JAVA" ]] || die "JAVA=$JAVA is not executable"
    version="$(java_version "$JAVA")"
    [[ -n "$version" ]] && (( ${version%%.*} >= 21 )) || die "JAVA=$JAVA is not Java 21+"
else
    JAVA="$(find_java)" || die "no Java 21+ found; install a JDK/JRE 21+ or set JAVA=/path/to/java"
fi

command -v ffmpeg >/dev/null && command -v ffprobe >/dev/null \
    || echo "warning: ffmpeg/ffprobe not on PATH; set their paths in Server settings -> Transcoding" >&2

# Build
JAR="$REPO/streamhog-api/build/libs/streamhog-api.jar"
CLIENT="$REPO/streamhog-ng-client/dist/streamhog-ng-client/browser"
if [[ -z "${SKIP_BUILD:-}" ]]; then
    (cd "$REPO" && ./gradlew :streamhog-api:bootJar)
    (cd "$REPO/streamhog-ng-client" && npm ci && npm run build)
fi
[[ -f "$JAR" && -f "$CLIENT/index.html" ]] || die "build artifacts missing (run without SKIP_BUILD)"

[[ -n "$SUDO" ]] && sudo -v

# Save settings for the next run
$SUDO install -d -m 755 /etc/streamhog
{
    for key in "${SETTINGS[@]}"; do
        echo "$key=${!key}"
    done
} | $SUDO tee "$CONF" >/dev/null

# nginx
install_nginx() {
    if command -v pacman >/dev/null; then
        $SUDO pacman -S --needed --noconfirm nginx
    elif command -v apt-get >/dev/null; then
        $SUDO apt-get update && $SUDO apt-get install -y nginx
    elif command -v dnf >/dev/null; then
        $SUDO dnf install -y nginx
    elif command -v zypper >/dev/null; then
        $SUDO zypper --non-interactive install nginx
    else
        die "nginx is not installed and no supported package manager was found; install nginx and re-run"
    fi
}
command -v nginx >/dev/null || [[ -x /usr/sbin/nginx ]] || install_nginx

# Some distros (e.g. Arch) ship an nginx.conf that doesn't include conf.d/; replace it with a minimal one
if ! grep -q 'conf.d/\*.conf' /etc/nginx/nginx.conf 2>/dev/null; then
    [[ -f /etc/nginx/nginx.conf ]] && $SUDO cp /etc/nginx/nginx.conf /etc/nginx/nginx.conf.orig
    $SUDO install -m 644 "$REPO/deploy/nginx.conf" /etc/nginx/nginx.conf
    echo "Replaced /etc/nginx/nginx.conf (original saved as nginx.conf.orig)"
fi
$SUDO install -d /etc/nginx/conf.d

# Templates
read_write_paths="$DEST"
for dir in $MEDIA_DIRS; do
    read_write_paths+=" -${dir%/}"
done
groups=""
for group in render video; do
    getent group "$group" >/dev/null && groups+=" $group"
done
supplementary_groups="# SupplementaryGroups= (no render/video group on this system)"
[[ -n "$groups" ]] && supplementary_groups="SupplementaryGroups=${groups# }"

render() {
    # "|" can't appear in any of the values (paths, ports, JVM options)
    sed -e "s|@DEST@|$DEST|g" \
        -e "s|@HTTP_PORT@|$HTTP_PORT|g" \
        -e "s|@API_PORT@|$API_PORT|g" \
        -e "s|@JAVA@|$JAVA|g" \
        -e "s|@JAVA_OPTS@|$JAVA_OPTS|g" \
        -e "s|@READ_WRITE_PATHS@|$read_write_paths|g" \
        -e "s|@SUPPLEMENTARY_GROUPS@|$supplementary_groups|g" \
        "$1"
}
render "$REPO/deploy/streamhog.nginx.conf" | $SUDO tee /etc/nginx/conf.d/streamhog.conf >/dev/null
render "$REPO/deploy/streamhog.service" | $SUDO tee /etc/systemd/system/streamhog.service >/dev/null
$SUDO chmod 644 /etc/nginx/conf.d/streamhog.conf /etc/systemd/system/streamhog.service

# Upgrade: back up the database with the installed version before the new one migrates it
if [[ -z "${SKIP_BACKUP:-}" && -f "$DEST/data/streamhogdb.mv.db" && -f "$DEST/streamhog-api.jar" ]]; then
    BACKUP_NAME=streamhog-pre-upgrade "$REPO/deploy/backup.sh"
fi

# Service user and files
nologin="$(command -v nologin || echo /usr/sbin/nologin)"
id streamhog >/dev/null 2>&1 || $SUDO useradd --system --home-dir "$DEST" --shell "$nologin" streamhog
$SUDO install -d -m 755 -o streamhog -g streamhog "$DEST"
$SUDO install -d -m 2770 -o streamhog -g streamhog "$DEST/data"
$SUDO install -m 644 -o streamhog -g streamhog "$JAR" "$DEST/streamhog-api.jar"
$SUDO rm -rf "$DEST/client.new"
$SUDO cp -r "$CLIENT" "$DEST/client.new"
$SUDO chmod -R a+rX "$DEST/client.new"
$SUDO rm -rf "$DEST/client"
$SUDO mv "$DEST/client.new" "$DEST/client"

# Start
$SUDO systemctl daemon-reload
$SUDO systemctl enable streamhog nginx
$SUDO systemctl restart streamhog
$SUDO nginx -t
$SUDO systemctl restart nginx

echo "Waiting for backend..."
for _ in $(seq 60); do
    curl -fs -o /dev/null "http://127.0.0.1:$API_PORT/api-docs" && break
    sleep 2
done
systemctl --no-pager status streamhog nginx | grep -E '●|Active:' || true
echo "StreamHog: http://$(hostname):$HTTP_PORT"
