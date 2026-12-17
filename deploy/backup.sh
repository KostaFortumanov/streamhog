#!/usr/bin/env bash
# Backs up the database of a StreamHog installed by deploy/install.sh. Works while the service is running
# (H2 online backup), so there is no downtime.
#
# Usage: deploy/backup.sh               database only (small; images are downloaded again if lost)
#        deploy/backup.sh --metadata    also include <DEST>/data/metadata (posters, backdrops, subtitles, ...)
#
# Writes <BACKUP_DIR>/streamhog-<yyyyMMdd-HHmmss>.tar; restore it with deploy/restore.sh.
# DEST and JAVA come from /etc/streamhog/install.env. Other settings (environment variables):
#   BACKUP_DIR   where backups are written                     default <DEST>/backups
#   BACKUP_KEEP  how many backups to keep; older ones are      default 10 (0 = keep all)
#                deleted (pre-restore backups are never deleted)
#   BACKUP_NAME  name prefix of the archive                    default streamhog
set -euo pipefail

CONF=/etc/streamhog/install.env

SUDO=""
[[ $EUID -ne 0 ]] && SUDO=sudo

die() { echo "error: $*" >&2; exit 1; }

with_metadata=""
for arg in "$@"; do
    case "$arg" in
        --metadata) with_metadata=1 ;;
        -h|--help) sed -n '2,/^set -euo/p' "$0" | sed '$d; s/^# \{0,1\}//'; exit 0 ;;
        *) die "unknown argument: $arg" ;;
    esac
done

[[ -r "$CONF" ]] || die "$CONF not found; is StreamHog installed with deploy/install.sh?"
DEST="$(sed -n 's/^DEST=//p' "$CONF")"
JAVA="$(sed -n 's/^JAVA=//p' "$CONF")"
BACKUP_DIR="${BACKUP_DIR:-$DEST/backups}"
BACKUP_DIR="${BACKUP_DIR%/}"
BACKUP_KEEP="${BACKUP_KEEP:-10}"
BACKUP_NAME="${BACKUP_NAME:-streamhog}"
DB_USER="${DB_USER:-sa}"
DB_PASSWORD="${DB_PASSWORD:-password}"

[[ -f "$DEST/data/streamhogdb.mv.db" ]] || die "no database at $DEST/data/streamhogdb.mv.db"
[[ "$BACKUP_KEEP" =~ ^[0-9]+$ ]] || die "BACKUP_KEEP must be a number"
[[ "$BACKUP_NAME" =~ ^[A-Za-z0-9._-]+$ ]] || die "BACKUP_NAME may only contain letters, digits, '.', '_' and '-'"

# Runs a command as the service user, with the service's umask so the files stay group-accessible
as_service() {
    if [[ $EUID -eq 0 ]]; then
        (cd / && umask 0007 && runuser -u streamhog -- "$@")
    else
        (cd / && umask 0007 && sudo -u streamhog -- "$@")
    fi
}

# The H2 tools are inside the Spring Boot jar; PropertiesLauncher runs a main class from it
h2() {
    local main="$1"
    shift
    as_service "$JAVA" -cp "$DEST/streamhog-api.jar" -Dloader.main="org.h2.tools.$main" \
        org.springframework.boot.loader.launch.PropertiesLauncher "$@"
}

# The running service writes the online backup, and it may only write under DEST, so the database zip
# goes to a staging folder there first
staging="$DEST/backups/.staging-$$"
cleanup() { $SUDO rm -rf "$staging"; }
trap cleanup EXIT
$SUDO install -d -m 2770 -o streamhog -g streamhog "$DEST/backups" "$staging"

echo "Backing up database..."
# AUTO_SERVER connects to the running service, or opens the file directly if it is stopped
h2 Shell -url "jdbc:h2:file:$DEST/data/streamhogdb;AUTO_SERVER=TRUE" -user "$DB_USER" -password "$DB_PASSWORD" \
    -sql "BACKUP TO '$staging/streamhogdb.zip'" >/dev/null
$SUDO test -s "$staging/streamhogdb.zip" || die "H2 did not write a backup"

$SUDO install -d -m 750 "$BACKUP_DIR"
archive="$BACKUP_DIR/$BACKUP_NAME-$(date +%Y%m%d-%H%M%S).tar"
contents=(-C "$staging" streamhogdb.zip)
if [[ -n "$with_metadata" && -d "$DEST/data/metadata" ]]; then
    echo "Adding metadata..."
    contents+=(-C "$DEST/data" metadata)
fi
$SUDO tar -cf "$archive.part" "${contents[@]}"
$SUDO chmod 640 "$archive.part"
$SUDO mv "$archive.part" "$archive"
echo "Backup: $archive ($($SUDO du -h "$archive" | cut -f1))"

# Retention: only regular backups of this name; pre-restore safety backups are left alone
if (( BACKUP_KEEP > 0 )); then
    mapfile -t old < <($SUDO find "$BACKUP_DIR" -maxdepth 1 -name "$BACKUP_NAME-[0-9]*-[0-9]*.tar" | sort -r \
        | tail -n +$((BACKUP_KEEP + 1)))
    for file in "${old[@]}"; do
        $SUDO rm -f "$file"
        echo "Deleted old backup $file"
    done
fi
