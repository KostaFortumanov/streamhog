#!/usr/bin/env bash
# Restores a backup made by deploy/backup.sh into a StreamHog installed by deploy/install.sh.
#
# Usage: deploy/restore.sh <backup.tar>         asks for confirmation
#        deploy/restore.sh -y <backup.tar>      no confirmation
#        deploy/restore.sh --list               lists the backups in BACKUP_DIR
#
# The service is stopped while restoring and started again afterwards. Before anything is replaced, the
# current database is saved as <BACKUP_DIR>/streamhog-pre-restore-<timestamp>.tar. If the backup contains
# metadata, the current <DEST>/data/metadata is moved aside to metadata.pre-restore-<timestamp>.
#
# A backup from an older version is migrated by Flyway when the service starts. A backup from a newer version
# than the installed one won't start: install that version first.
#
# DEST and JAVA come from /etc/streamhog/install.env; BACKUP_DIR as in deploy/backup.sh.
set -euo pipefail

DEPLOY="$(cd "$(dirname "$0")" && pwd)"
CONF=/etc/streamhog/install.env

SUDO=""
[[ $EUID -ne 0 ]] && SUDO=sudo

die() { echo "error: $*" >&2; exit 1; }

[[ -r "$CONF" ]] || die "$CONF not found; is StreamHog installed with deploy/install.sh?"
DEST="$(sed -n 's/^DEST=//p' "$CONF")"
JAVA="$(sed -n 's/^JAVA=//p' "$CONF")"
BACKUP_DIR="${BACKUP_DIR:-$DEST/backups}"
BACKUP_DIR="${BACKUP_DIR%/}"

yes=""
archive=""
for arg in "$@"; do
    case "$arg" in
        -y|--yes) yes=1 ;;
        --list)
            $SUDO find "$BACKUP_DIR" -maxdepth 1 -name '*.tar' -printf '%TY-%Tm-%Td %TH:%TM  %10s  %p\n' 2>/dev/null \
                | sort || true
            exit 0 ;;
        -h|--help) sed -n '2,/^set -euo/p' "$0" | sed '$d; s/^# \{0,1\}//'; exit 0 ;;
        -*) die "unknown option: $arg" ;;
        *) [[ -z "$archive" ]] || die "only one backup can be restored"; archive="$arg" ;;
    esac
done
[[ -n "$archive" ]] || die "usage: deploy/restore.sh [-y] <backup.tar>   (deploy/restore.sh --list shows backups)"
# A bare file name refers to BACKUP_DIR
[[ "$archive" == */* || -f "$archive" ]] || archive="$BACKUP_DIR/$archive"
$SUDO test -f "$archive" || die "$archive not found"
archive="$($SUDO realpath "$archive")"

entries="$($SUDO tar -tf "$archive")" || die "$archive is not a tar archive"
grep -qx 'streamhogdb.zip' <<< "$entries" || die "$archive is not a StreamHog backup (no streamhogdb.zip)"
with_metadata=""
grep -q '^metadata/' <<< "$entries" && with_metadata=1

echo "Restore $archive into $DEST"
echo "  database: yes"
echo "  metadata: ${with_metadata:+yes}${with_metadata:-no (current images are kept)}"
if [[ -z "$yes" ]]; then
    read -r -p "This replaces the current data. Continue? [y/N] " answer
    [[ "$answer" == [yY]* ]] || { echo "Cancelled"; exit 1; }
fi

as_service() {
    if [[ $EUID -eq 0 ]]; then
        (cd / && umask 0007 && runuser -u streamhog -- "$@")
    else
        (cd / && umask 0007 && sudo -u streamhog -- "$@")
    fi
}

stamp="$(date +%Y%m%d-%H%M%S)"
work="$DEST/backups/.restore-$$"
cleanup() { $SUDO rm -rf "$work"; }
trap cleanup EXIT
$SUDO install -d -m 2770 -o streamhog -g streamhog "$DEST/backups" "$work"
$SUDO tar -xf "$archive" -C "$work" --no-same-owner
$SUDO chown -R streamhog:streamhog "$work"

was_active=""
if systemctl is-active --quiet streamhog; then
    was_active=1
    echo "Stopping streamhog..."
    $SUDO systemctl stop streamhog
fi

# Safety copy of what is about to be replaced (the service is stopped, so this is a consistent copy)
if [[ -f "$DEST/data/streamhogdb.mv.db" ]]; then
    BACKUP_NAME=streamhog-pre-restore BACKUP_KEEP=0 "$DEPLOY/backup.sh"
fi

echo "Restoring database..."
$SUDO rm -f "$DEST"/data/streamhogdb.{mv,trace,lock}.db
as_service "$JAVA" -cp "$DEST/streamhog-api.jar" -Dloader.main=org.h2.tools.Restore \
    org.springframework.boot.loader.launch.PropertiesLauncher \
    -file "$work/streamhogdb.zip" -dir "$DEST/data" -db streamhogdb
$SUDO test -f "$DEST/data/streamhogdb.mv.db" || die "database was not restored; the previous one is in the pre-restore backup"

if [[ -n "$with_metadata" ]]; then
    echo "Restoring metadata..."
    if [[ -d "$DEST/data/metadata" ]]; then
        $SUDO mv "$DEST/data/metadata" "$DEST/data/metadata.pre-restore-$stamp"
        echo "Previous metadata moved to $DEST/data/metadata.pre-restore-$stamp (delete it once all is well)"
    fi
    $SUDO mv "$work/metadata" "$DEST/data/metadata"
    $SUDO chmod -R u+rwX,g+rwX,o-rwx "$DEST/data/metadata"
fi

if [[ -n "$was_active" ]]; then
    echo "Starting streamhog..."
    $SUDO systemctl start streamhog
fi
echo "Restored $archive"
