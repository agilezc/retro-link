# Third-party assets / 第三方素材

The Play Station research theme reuses PSP interface images, original font glyph data and UI audio extracted from a local Sony PSP 6.61 firmware research dump. These are Sony assets, not newly generated art or original Retro Link compositions. This repository does not grant a license to third-party assets or represent this project as an official Sony product. Local provenance is also recorded in `legacy/src/main/assets/play/SOURCES.txt` and `legacy/PSP-AUDIO-SOURCES.txt`.

Play Station 研究主题使用来自本地 PSP 6.61 固件研究拆包的界面图像、字体字形及音效；这些素材的权利属于原权利人。本仓库不对第三方素材另行授予许可，也不代表索尼官方产品。

- Original Latin glyphs: `ltn0.pgf`; original Chinese glyphs: `gb3s1518.bwfon`; UI atlas may also use `jpn0.pgf` fallbacks.
- Glyph parsing research used intraFont and emulator references. Their licenses do not license Sony firmware font data.
- Xperia PLAY badge: supplied by the project owner for this theme.
- Noto font assets retain their bundled OFL and source notices in `host/src/main/assets` and `legacy/src/main/assets`.
- The animated wave background is a procedural approximation, not decoded firmware rendering code.
- No full PSP firmware updater, device backups, personal SMS records or signing keystore is included in this source snapshot.

The optional `tools/build-play-ui-glyphs.py` asset regeneration script requires the separate local font-research directory and firmware dump. Normal Android builds use the committed assets and do not require that directory.
