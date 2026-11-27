package dev.chuva.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class UnitsTest {
    private val ptBR = Locale.forLanguageTag("pt-BR")

    @Test fun precipMmPtBr() = assertEquals("0,5", formatPrecip(0.5, PrecipUnit.MM, ptBR, withUnit = false))
    @Test fun precipMmIntegerWithUnit() = assertEquals("4 mm", formatPrecip(4.0, PrecipUnit.MM, ptBR, withUnit = true))
    @Test fun precipInch() = assertEquals("0.157 in", formatPrecip(4.0, PrecipUnit.INCH, Locale.US, withUnit = true))
    @Test fun precipInchSmallNotZero() = assertEquals("0.004", formatPrecip(0.1, PrecipUnit.INCH, Locale.US, withUnit = false))
    @Test fun tempCelsius() = assertEquals("23°", formatTemp(22.6, TempUnit.CELSIUS))
    @Test fun tempFahrenheit() = assertEquals("73°", formatTemp(22.6, TempUnit.FAHRENHEIT))
    @Test fun tempNoNegativeZero() = assertEquals("0°", formatTemp(-0.4, TempUnit.CELSIUS))
    @Test fun tempNegative() = assertEquals("-3°", formatTemp(-2.6, TempUnit.CELSIUS))

    @Test fun defaultsUs() = assertEquals(Settings(TempUnit.FAHRENHEIT, PrecipUnit.INCH), defaultSettings(Locale.US))
    @Test fun defaultsBrazil() = assertEquals(Settings(TempUnit.CELSIUS, PrecipUnit.MM), defaultSettings(ptBR))
    @Test fun defaultsUk() = assertEquals(Settings(TempUnit.CELSIUS, PrecipUnit.MM), defaultSettings(Locale.UK))
}
