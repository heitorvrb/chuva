# Publicação na Google Play

## Antes do primeiro upload

- [ ] **applicationId**: hoje é `dev.chuva` (provisório). Não muda depois de publicado — definir o definitivo em `app/build.gradle.kts`.
- [ ] Gerar a chave de upload em `signing/` (fora do git), como no streak:
      `signing/release.jks` + `signing/signing.properties` com `CHUVA_KEYSTORE`, `CHUVA_KEYSTORE_PASSWORD`, `CHUVA_KEY_ALIAS`, `CHUVA_KEY_PASSWORD`.
- [ ] `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
- [ ] Publicar `docs/privacy-policy.md` numa URL pública (ex.: GitHub Pages) e informar no Console.

## Data safety (formulário)

- Coleta de dados: **Localização aproximada** — *não coletada* no sentido da Play (fica só no aparelho; as coordenadas da cidade vão à Open-Meteo para buscar a previsão: declarar como "compartilhada" com finalidade "Funcionalidade do app", não vinculada ao usuário, opcional).
- Nenhum outro dado. Sem anúncios. Sem compras. Criptografia em trânsito: sim (HTTPS).

## Conteúdo da ficha

- Categoria: Clima. Classificação: Livre.
- Gratuito e sem anúncios — condição da Open-Meteo gratuita (uso não comercial). Créditos: "Weather data by Open-Meteo.com" (CC BY 4.0) na descrição da loja.
- Idiomas da ficha: en-US (padrão), pt-BR, es, fr, de, it, ru, tr, id, ja, ko, zh-CN, hi.
