package com.gymlog.app.domain

/** Onde fica um valor em relação ao intervalo de referência. */
enum class RefLevel { BELOW, WITHIN, ABOVE, WELL_ABOVE }

/**
 * Relação cintura/altura. Referência para adultos (NICE 2022), igual para homens e mulheres:
 * 0,4–0,49 sem risco acrescido; 0,5–0,59 risco acrescido; ≥ 0,6 risco elevado.
 * Abaixo de 0,4 fica fora do intervalo habitual.
 */
fun waistToHeight(waistCm: Double, heightCm: Double) = waistCm / heightCm

fun whtrLevel(ratio: Double) = when {
    ratio < 0.4 -> RefLevel.BELOW
    ratio < 0.5 -> RefLevel.WITHIN
    ratio < 0.6 -> RefLevel.ABOVE
    else -> RefLevel.WELL_ABOVE
}

/** Cintura máxima recomendada para a altura: metade da altura. */
fun maxWaistCm(heightCm: Double) = heightCm * 0.5

/**
 * Índice de massa corporal: peso / altura². Intervalos da OMS para adultos (iguais para ambos os sexos):
 * < 18,5 abaixo; 18,5–24,9 saudável; 25–29,9 acima; ≥ 30 bem acima.
 */
fun bmi(weightKg: Double, heightCm: Double): Double {
    val m = heightCm / 100
    return weightKg / (m * m)
}

fun bmiLevel(value: Double) = when {
    value < 18.5 -> RefLevel.BELOW
    value < 25.0 -> RefLevel.WITHIN
    value < 30.0 -> RefLevel.ABOVE
    else -> RefLevel.WELL_ABOVE
}

/** Intervalo de peso saudável para a altura (IMC 18,5–24,9), em kg. */
fun healthyWeightRange(heightCm: Double): ClosedFloatingPointRange<Double> {
    val m2 = (heightCm / 100) * (heightCm / 100)
    return (18.5 * m2)..(24.9 * m2)
}
