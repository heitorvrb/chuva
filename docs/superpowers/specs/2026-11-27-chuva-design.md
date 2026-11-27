# Chuva — design

Data: 2026-11-27

## Intenção

Os apps de clima têm coisa demais. O recurso que realmente importa para o usuário é o
**gráfico de barras de precipitação em mm por hora** do Meteored (Android). O Chuva é um app
Android com uma única tela e duas informações: temperatura e chuva por hora. Nenhuma distração.

A referência visual e funcional é o **Meteored**, não outros apps open source (Breezy etc.).

## Objetivos

- Mostrar, para a cidade selecionada:
  - temperatura atual;
  - temperatura mínima e máxima do dia;
  - gráfico de barras de precipitação por hora (mm), 24 barras.
- Navegar entre **Hoje** e **Amanhã**.
- Lista de cidades: adicionar (por busca de nome ou pela localização atual via GPS) e remover.
- Widget 2×1 na tela inicial mostrando o gráfico de chuva por hora do dia, para uma cidade
  escolhida da lista, com fundo de opacidade configurável.

## Não-objetivos

- Linha de temperatura no gráfico, ícones de condição, vento, umidade, abas "Resumo/Chuva/
  Temperatura/Vento", previsão de vários dias além de amanhã, alertas, radar.
- Destaque da hora atual no gráfico.
- Nome da cidade no widget.

## Anti-objetivos (seria fracasso mesmo funcionando)

- Tela poluída, com informação além das duas pedidas.
- Depender de Google Play Services ou de qualquer serviço do Google.
- Exigir API key ou conta.
- Pedir localização em segundo plano.

## Restrições

- Kotlin + Jetpack Compose. Distribuído como APK instalável **e publicado na Google Play Store**
  (gratuito). Isso exige: targetSdk atual exigido pela Play, política de privacidade (o app usa
  localização), formulário Data Safety e assinatura de release.
- Open-Meteo gratuita é só para uso não comercial: o app é gratuito e sem anúncios (decidido).
- Dados: Open-Meteo (Forecast API e Geocoding API), sem API key (uso não comercial).
- Gráfico desenhado à mão (sem biblioteca de gráficos).
- Sem Google Play Services: localização via `android.location.LocationManager`.
- **Idioma:** segue o idioma do sistema. Prioridade: inglês (padrão/fallback) e português
  (pt-BR). Além disso, traduzir para os idiomas mais comuns da Play Store, para atender a maioria
  dos usuários: espanhol, francês, alemão, italiano, russo, turco, indonésio, japonês, coreano,
  chinês simplificado e hindi. *(lista: chamada minha)* Árabe/hebraico (RTL) ficam de fora por
  ora. O app tem poucos textos, então traduzir é barato.
- **Números e horas** formatados pela localidade do sistema (vírgula ou ponto decimal; relógio
  12 h ou 24 h conforme o sistema).
- **Temperatura:** °C ou °F, escolhida em Configurações. Padrão pela região do sistema (°F nos EUA
  e poucos outros, °C no resto).
- **Chuva:** mm por padrão. *(chamada minha)* Opção de polegadas nas Configurações, com padrão
  pela região (EUA → in). A Open-Meteo entrega as duas unidades.
- O app é **gratuito e sem anúncios** (condição para usar a Open-Meteo gratuita).

## Abordagens consideradas

1. **Kotlin + Compose, gráfico com desenho próprio compartilhado entre app e widget (escolhida).**
   Uma única rotina de desenho do gráfico: no app desenha no Canvas do Compose; no widget
   (Glance, que não tem Canvas) renderiza o mesmo desenho num Bitmap exibido como imagem.
   Visual idêntico nos dois lugares, sem dependências pesadas.
2. Biblioteca de gráficos (Vico, MPAndroidChart): pesa e não funciona dentro de widget —
   descartada.
3. Flutter / web: foge da stack escolhida pelo usuário — descartada.

## O que foi decidido

### Tela principal

```
 São Paulo                         ◀ ▶ (deslizar troca de cidade)
 23°        mín 17°  máx 25°
 [ Hoje | Amanhã ]

        0,7
    0,5 ▐▌ 0,5                         0,5     0,3     0,3 0,5
    ▐▌  ▐▌ ▐▌ 0,1               0,3 ▐▌ 0,2 ▐▌ 0,1  ▐▌  ▐▌
────▐▌──▐▌─▐▌─▐▌────────────────▐▌──▐▌─▐▌──▐▌─▐▌───▐▌──▐▌──
 01  |  04  |  07  |  10  |  13  |  16  |  19  |  22  |
```

- Topo: nome da cidade, temperatura atual, mínima e máxima do dia.
- Seletor Hoje / Amanhã.
- Deslizar horizontalmente troca de cidade (ordem da lista).
- Acesso à gestão de cidades (adicionar/remover) a partir dessa tela.

### Gráfico (igual ao Meteored, só as barras)

- 24 barras azuis, uma por hora, numa faixa horizontal, fundo escuro.
- Valor acima de cada barra na unidade escolhida, com o separador decimal da localidade (ex.: `0,5` em pt-BR, `0.5` em en).
- Hora sem chuva: sem barra e sem rótulo.
- Eixo X com tique em cada hora e rótulo a cada 3 horas (01, 04, 07, 10, 13, 16, 19, 22), no
  formato de hora do sistema.
- Escala vertical ajustada ao maior valor do dia exibido, com **escala mínima** (ex.: 2 mm),
  para que 0,1 mm não pareça temporal. *(chamada minha)*
- "Hoje" e "Amanhã" são os dias **no fuso da cidade** (`timezone=auto`), não do celular.
  *(chamada minha)*
- Sem destaque da hora atual.

### Cidades

- O app mantém uma lista de cidades persistida localmente.
- Adicionar: busca por nome (Open-Meteo Geocoding) ou "usar minha localização" (GPS uma vez,
  com o app aberto). A cidade vinda do GPS entra na lista com o nome genérico
  **"Minha localização"** (sem geocodificação reversa, sem serviço extra).
- Renomear qualquer cidade da lista.
- Remover cidades da lista.
- Permissão de localização só em primeiro plano, pedida quando o usuário usa a localização.

### Widget 2×1

- Ao colocar o widget na tela inicial, o usuário escolhe uma cidade da lista (tela de
  configuração do widget). Vários widgets = várias cidades.
- Mostra **só o gráfico** de chuva por hora do **dia atual** daquela cidade — sem nome de cidade,
  sem temperatura.
- Tamanho padrão e principal: 2×1. Redimensionável.
- **Sempre 24 barras, uma por hora**, em qualquer tamanho; hora com 0 mm ocupa sua posição com
  altura zero.
- **Legenda de horas embaixo, com o mínimo de números que caiba**: em 2×1, por exemplo só
  6, 12 e 18 (ou só 12 no meio, se o espaço for menor). Cada número fica alinhado à barra da
  sua hora. Em tamanhos maiores pode ter mais rótulos (ex.: 0, 6, 12, 18).
- **Só um valor de chuva no widget: o maior do dia** (ex.: `4 mm`), escrito em cima da barra
  mais alta ou, se não couber ali, no espaço livre do widget (ex.: no centro). Se houver
  empate, a primeira dessas horas. Dia sem chuva: nenhum valor. *(empate e dia seco: chamada minha)*
- A rotina de desenho é a mesma do app, com elementos opcionais conforme o espaço.
- Troca para o dia seguinte quando vira o dia (meia-noite **no fuso da cidade**). Ao longo do dia os valores
  das barras são atualizados com as previsões mais recentes.
- Fundo com opacidade configurável.

### Dados e atualização

- Uma chamada à Forecast API por cidade: `hourly=temperature_2m,precipitation`,
  `daily=temperature_2m_min,temperature_2m_max`, `current=temperature_2m`,
  `timezone=auto`, `forecast_days=2`.
- Cache local da última resposta por cidade; app e widget leem do cache.
- Atualização periódica a cada ~60 min via WorkManager, mais atualização ao abrir o app.

## Deixado ao construtor (com a decisão sugerida)

- **Opacidade do widget:** controle deslizante na tela de configuração do widget, por widget.
  *(chamada minha)*
- **Na aba Amanhã:** não há "temperatura atual"; mostrar só mín./máx. *(chamada minha)*
- **Convenção da hora:** o valor `precipitation` da Open-Meteo na hora H é o acumulado da hora
  anterior. Exibir o valor na posição H, como a API entrega. *(chamada minha)*
- **Temperaturas:** arredondadas para inteiro. Precipitação: 1 casa decimal. *(chamada minha)*
- **Sem rede:** mostrar o cache e quando foi atualizado. *(chamada minha)*
- **Toque no widget:** abre o app na cidade do widget. *(chamada minha)*
- **Virada do dia no widget:** agendar atualização à meia-noite do fuso de cada cidade (além do
  ciclo periódico).
- **Widget de cidade removida:** comportamento a critério do construtor (ex.: mensagem pedindo
  reconfiguração).
- Versão mínima do Android, persistência (DataStore/Room), estrutura de módulos, cores exatas.
