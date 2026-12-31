#!/bin/bash
# Build a self-contained macOS app for the current Mac.
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d "${TMPDIR:-/tmp}/naqal.XXXXXXXX")
trap 'rm -rf "$work"' EXIT
app="$HOME/Desktop/Naqal.app"
if [[ -d /Applications/Naqal.app ]]; then
    app=/Applications/Naqal.app
fi
build_only=false
case "${1:-}" in
    --build-only) build_only=true ;;
    "") ;;
    *) echo "Usage: $0 [--build-only]" >&2; exit 2 ;;
esac
data="$HOME/Library/Application Support/Naqal"
id=com.naqal.desktop
if [[ "$build_only" == false && -e "$app" ]]; then
    if [[ -L "$app" || $(plutil -extract CFBundleIdentifier raw "$app/Contents/Info.plist") != "$id" ]]; then
        echo "Move the unrelated $app before installing." >&2
        exit 1
    fi
    if pgrep -x Naqal >/dev/null; then
        echo "Quit Naqal before reinstalling." >&2
        exit 1
    fi
fi

mkdir -p "$work/input/fx" "$work/Naqal.iconset"
mvn -q -Dnaqal.output="$work/classes" compile org.apache.maven.plugins:maven-dependency-plugin:3.7.0:copy-dependencies \
    -DincludeScope=runtime -DoutputDirectory="$work/deps"
cp target/native/libNaqal.dylib "$work/input/"
jar --create --file "$work/input/Naqal.jar" -C "$work/classes" .
for lib in "$work"/deps/*.jar; do
    case "${lib##*/}" in
        javafx-*-mac*.jar) cp "$lib" "$work/input/fx/" ;;
        javafx-*) ;; # empty platform-independent markers
        *) cp "$lib" "$work/input/" ;;
    esac
done

icon=ui/overlay/view/wizard.png
for size in 16 32 128 256 512; do
    base="$work/Naqal.iconset/icon_${size}x${size}"
    sips -z "$size" "$size" "$icon" --out "$base.png" >/dev/null
    sips -z "$((2*size))" "$((2*size))" "$icon" --out "$base@2x.png" >/dev/null
done
iconutil -c icns "$work/Naqal.iconset"
jpackage --type app-image --name Naqal --app-version 1.1.2 \
    --mac-package-identifier "$id" --mac-package-name Naqal --icon "$work/Naqal.icns" \
    --input "$work/input" --dest "$work" --main-jar Naqal.jar --main-class overlay.Launcher \
    --add-modules java.se,jdk.unsupported,jdk.crypto.ec,jdk.unsupported.desktop \
    --java-options '--module-path=$APPDIR/fx' --java-options '--add-modules=javafx.controls' \
    --java-options '--enable-native-access=javafx.graphics,ALL-UNNAMED' \
    --java-options '-Xdock:name=Naqal' --java-options '-Xdock:icon=$APPDIR/../Resources/Naqal.icns'

codesign --verify --deep --strict "$work/Naqal.app"
if [[ "$build_only" == true ]]; then
    dest=$(mktemp -d "$PWD/target/package.XXXXXXXX")
    mv "$work/Naqal.app" "$dest/"
    echo "Built $dest/Naqal.app"
    exit 0
fi
mkdir -p "$data/settings" "$data/skills"
if [[ ! -e "$data/settings/settings.json" ]]; then
    install -m 600 settings/settings.json "$data/settings/settings.json"
fi
if [[ ! -e "$data/skills/baseSkill.md" ]]; then
    cp skills/baseSkill.md "$data/skills/"
fi
if [[ ! -w "${app%/*}" ]]; then
    echo "No write access to ${app%/*}. Use --build-only and install the verified app manually." >&2
    exit 1
fi
if [[ -e "$app" ]]; then
    backup=$(mktemp -d "$HOME/.Trash/Naqal.XXXXXXXX")
    mv "$app" "$backup/"
fi
if ! mv "$work/Naqal.app" "$app"; then
    if [[ -n "${backup:-}" && ! -e "$app" ]]; then mv "$backup/Naqal.app" "$app"; fi
    exit 1
fi
echo "Installed $app"
