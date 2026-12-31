#!/bin/bash
# Build a self-contained macOS app for the current Mac.
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d "${TMPDIR:-/tmp}/naqal.XXXXXXXX")
trap 'rm -rf "$work"' EXIT
app="$HOME/Desktop/Naqal.app"
data="$HOME/Library/Application Support/Naqal"
id=com.naqal.desktop
if [[ -e "$app" ]]; then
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
mvn -q compile org.apache.maven.plugins:maven-dependency-plugin:3.7.0:copy-dependencies \
    -DincludeScope=runtime -DoutputDirectory="$work/deps"
jar --create --file "$work/input/Naqal.jar" -C target/classes .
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
jpackage --type app-image --name Naqal --app-version 1.0.0 \
    --mac-package-identifier "$id" --mac-package-name Naqal --icon "$work/Naqal.icns" \
    --input "$work/input" --dest "$work" --main-jar Naqal.jar --main-class overlay.Launcher \
    --add-modules java.se,jdk.unsupported,jdk.crypto.ec,jdk.unsupported.desktop \
    --java-options '--module-path=$APPDIR/fx' --java-options '--add-modules=javafx.controls' \
    --java-options '--add-exports=javafx.graphics/com.sun.glass.ui=ALL-UNNAMED' \
    --java-options '--enable-native-access=javafx.graphics,ALL-UNNAMED' \
    --java-options '-Xdock:name=Naqal' --java-options '-Xdock:icon=$APPDIR/../Resources/Naqal.icns'

mkdir -p "$data/settings" "$data/skills"
if [[ ! -e "$data/settings/settings.json" ]]; then
    install -m 600 settings/settings.json "$data/settings/settings.json"
fi
if [[ ! -e "$data/skills/baseSkill.md" ]]; then
    cp skills/baseSkill.md "$data/skills/"
fi
if [[ -e "$app" ]]; then
    backup=$(mktemp -d "$HOME/.Trash/Naqal.XXXXXXXX")
    mv "$app" "$backup/"
fi
mv "$work/Naqal.app" "$app"
echo "Installed $app"
