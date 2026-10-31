# 0.1.1 — BuWin Keyboard

- Fix IME root reparenting and height regression introduced by the suggestion wrapper.
- Place suggestions in the existing candidate strip without increasing root height.
- Remove the language switch beside Space in assets and native layout updates.
- Use context-aware Enter icons; preserve editor actions.
- Rename application, IME and launcher to BuWin Keyboard.
- Translate Hermes string tables and cover Fabric text, native titles and placeholders.
- Add desktop Android View measurement and rebuilt keyboard asset checks.
- Disable installation of test apps on the real phone at the user's request.

The original 0.1.0 checks did not cover the reported root-height regression. They are historical results, not proof of correct behavior for 0.1.1.
