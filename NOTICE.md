# Third-party notices

NeoRaven is distributed under the GNU General Public License, version 3 only.
The original NeoRaven source and resource credits are preserved in `README.md` and `LICENSE`.

## Epsilon

The Minecraft 26.3 multiloader build infrastructure and later rendering compatibility
code are ported from Epsilon by NekoyaHouse, licensed under GPL-3.0.

- Source: `C:/Users/liuyyx/Desktop/01-我的世界/eps-plus/Epsilon eps plus/Epsilon`
- Reference branch: `origin/26.3.x`
- Reference commit: `634e865790e960952fd6af2ef2428f3797da1058`
- Initial reused files: Gradle wrapper, root and module build scripts, and `buildSrc` multiloader conventions.

Each subsequently ported Epsilon Java source file retains a source header identifying
its origin. Epsilon copyright and license notices must remain with derivative files.

## Bundled libraries

- JLayer: MP3 decoder, distributed under its original LGPL license.
- ZXing Core 3.5.3: QR code generation, distributed under Apache-2.0.

ViaFabricPlus is an optional runtime dependency and is not bundled.
