# Publicação na Google Play

## Já pronto

- Pacote: `io.github.heitorvrb.chuva` (permanente).
- Chave de upload: `signing/upload.jks` + `signing/signing.properties` (fora do git). **Faça backup dos dois** num lugar seguro (gerenciador de senhas). Na Play, use "Play App Signing" (padrão): o Google guarda a chave do app; esta é só a de upload.
- Bundle: `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
- Textos e gráficos da ficha: `docs/play/`.
- Política de privacidade: `docs/privacy-policy.md`, servida pelo GitHub Pages em
  `https://heitorvrb.github.io/chuva/privacy-policy.html`.

## Para publicar

1. Criar o repositório público `heitorvrb/chuva` no GitHub e enviar o código:
   ```sh
   git remote add origin git@github.com:heitorvrb/chuva.git
   git push -u origin main
   ```
2. GitHub → Settings → Pages → Source: *Deploy from a branch*, branch `main`, pasta `/docs`.
   Conferir que a URL da política abre.
3. Play Console → Criar app → nome "Chuva", app, gratuito.
4. Ficha da loja: textos de `docs/play/listing.md`, ícone e gráfico de recursos de `docs/play/`, capturas de tela.
5. Conteúdo do app:
   - Política de privacidade: a URL acima.
   - Anúncios: **não**.
   - Acesso ao app: tudo disponível sem login.
   - Classificação de conteúdo: questionário → Livre.
   - Público-alvo: 13+ (evita exigências de apps infantis).
   - Data safety: ver abaixo.
   - App de notícias / governo / saúde / finanças: não.
6. Conta pessoal nova: a Play exige **teste fechado com 12 testadores por 14 dias** antes da produção.
   Criar a faixa de teste fechado, subir o AAB, convidar os testadores.
7. Depois dos 14 dias: pedir acesso à produção e promover a versão.

## Data safety

- Localização aproximada: **coletada** (sai do aparelho: as coordenadas vão à Open-Meteo para buscar a previsão).
  Finalidade: funcionalidade do app. Opcional. Não compartilhada com terceiros para outros fins. Não vinculada à identidade.
  Processada de forma efêmera pelo serviço de previsão.
- Nenhum outro dado. Criptografia em trânsito: sim (HTTPS). Exclusão: os dados ficam só no aparelho; desinstalar apaga.

## Nova versão

Aumentar `versionCode` e `versionName` em `app/build.gradle.kts`, `./gradlew bundleRelease`, subir o AAB.
