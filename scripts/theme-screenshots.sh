#!/bin/sh
# The README's pictures of the themes: docs/screenshots/theme-<name>.png, each the note, the agenda,
# the week and the month side by side, as docs/screenshots/overview.png shows the standard theme.
#
# The screens are drawn by the app itself on the sample notes in docs/screenshots/notes
# (ThemeGalleryTest, on the desktop: no phone, no server), then laid out here. Needs ImageMagick.
#
#   scripts/theme-screenshots.sh            every theme but the standard one
#   scripts/theme-screenshots.sh Glass      only that one
set -eu

cd "$(dirname "$0")/.."
command -v magick >/dev/null || { echo "ImageMagick (magick) is needed to lay the pictures out." >&2; exit 1; }

themes="${*:-Terminal Glass Millennium Classic}"
shots="$PWD/build/themes"
out=docs/screenshots

THEME_GALLERY="$shots" THEME_GALLERY_ONLY="$(echo "$themes" | tr ' ' ',')" \
    ./gradlew -q :composeApp:jvmTest --tests '*ThemeGalleryTest' --rerun

# As overview.png is laid out: four phones 508 px wide on its lavender, 2400 px across.
width=508
height=1099
corner=29
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
magick -size "${width}x${height}" xc:black -fill white \
    -draw "roundrectangle 0,0 $((width - 1)),$((height - 1)) $corner,$corner" "$work/mask.png"

for theme in $themes; do
    for screen in file agenda week month; do
        magick "$shots/$theme-$screen.png" -resize "${width}x${height}!" "$work/mask.png" \
            -alpha off -compose CopyOpacity -composite "$work/$screen.png"
    done
    lower="$(echo "$theme" | tr '[:upper:]' '[:lower:]')"
    magick -size 2400x1228 'xc:rgb(236,231,243)' \
        \( "$work/file.png" -background 'rgba(40,30,70,0.30)' -shadow 100x12+0+6 \) -geometry +44+46 -compose Over -composite \
        \( "$work/agenda.png" -background 'rgba(40,30,70,0.30)' -shadow 100x12+0+6 \) -geometry +629+46 -composite \
        \( "$work/week.png" -background 'rgba(40,30,70,0.30)' -shadow 100x12+0+6 \) -geometry +1214+46 -composite \
        \( "$work/month.png" -background 'rgba(40,30,70,0.30)' -shadow 100x12+0+6 \) -geometry +1799+46 -composite \
        "$work/file.png" -geometry +68+64 -composite \
        "$work/agenda.png" -geometry +653+64 -composite \
        "$work/week.png" -geometry +1238+64 -composite \
        "$work/month.png" -geometry +1823+64 -composite \
        -strip "$out/theme-$lower.png"
    echo "$out/theme-$lower.png"
done
