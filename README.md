# Chuva

App Android com duas informações e uma tela: temperatura e o gráfico de chuva em mm por hora (hoje e amanhã), mais um widget 2×1 com o gráfico do dia.

- Kotlin + Jetpack Compose, widget com Glance
- Dados: [Open-Meteo](https://open-meteo.com) (sem API key; CC BY 4.0)
- Sem Google Play Services; localização aproximada só com o app aberto
- 13 idiomas, °C/°F, mm/in, modo claro e escuro

## Build

```sh
./gradlew testDebugUnitTest      # testes
./gradlew assembleDebug          # APK de debug
./gradlew bundleRelease          # AAB para a Play (precisa de signing/, fora do git)
```

O JDK vem do Android Studio (`org.gradle.java.home` em `gradle.properties`).

[Política de privacidade](docs/privacy-policy.md)

## Licença

[GPL-3.0](LICENSE). Dados meteorológicos: Open-Meteo.com (CC BY 4.0).
