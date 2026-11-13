package com.example.apptcc.ui.game

object SchoolYears {
    val options = (1..5).map { "${it}ano" }
    const val guidance = "Selecione uma série do 1º ao 5º ano do Ensino Fundamental."

    fun supports(year: String) = year in options

    fun label(year: String) = if (supports(year)) year.replace("ano", "º ano") else "Série a atualizar"

    fun requireSupported(year: String) {
        require(supports(year)) { guidance }
    }
}
