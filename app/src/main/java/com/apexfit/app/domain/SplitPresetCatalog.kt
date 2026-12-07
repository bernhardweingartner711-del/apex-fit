package com.apexfit.app.domain

import com.apexfit.app.data.WorkoutTemplateEntity

data class SplitOption(
    val code: String,
    val shortLabel: String,
    val title: String,
    val daysPerWeek: Int,
    val dayPreview: String,
    val description: String
)

object SplitPresetCatalog {
    val allSplits: List<SplitOption> = listOf(
        SplitOption(
            code = "GK_2X",
            shortLabel = "2× GK",
            title = "2× Ganzkörper",
            daysPerWeek = 2,
            dayPreview = "Tag 1: GK A • Tag 2: GK B",
            description = "Kompakt für volle Wochen – jeder Muskel 2× pro Woche."
        ),
        SplitOption(
            code = "GK_3X",
            shortLabel = "3× GK",
            title = "3× Ganzkörper (GK / GK / GK)",
            daysPerWeek = 3,
            dayPreview = "Tag A • Tag B • Tag C",
            description = "Klassische 3-Tage-Rotation mit hoher Frequenz."
        ),
        SplitOption(
            code = "UL_GK",
            shortLabel = "OK / UK / GK",
            title = "Ober / Unter / Ganzkörper",
            daysPerWeek = 3,
            dayPreview = "Oberkörper • Unterkörper • Ganzkörper",
            description = "3 Tage mit klarer Trennung und Ganzkörper-Abschluss."
        ),
        SplitOption(
            code = "PP_GK",
            shortLabel = "Push / Pull / GK",
            title = "Push / Pull / Ganzkörper",
            daysPerWeek = 3,
            dayPreview = "Push • Pull • Ganzkörper",
            description = "Oberkörper-Fokus mit 3 Einheiten pro Woche."
        ),
        SplitOption(
            code = "PPL",
            shortLabel = "PPL (3T)",
            title = "Push / Pull / Legs (3 Tage)",
            daysPerWeek = 3,
            dayPreview = "Push • Pull • Legs",
            description = "Klare Aufteilung nach Drücken, Ziehen und Beinen."
        ),
        SplitOption(
            code = "UL_4X",
            shortLabel = "OK / UK (4T)",
            title = "Ober / Unter / Ober / Unter (V-Taper)",
            daysPerWeek = 4,
            dayPreview = "OK A • UK A • OK B • UK B (58 Sätze/Woche)",
            description = "V-Taper-Fokus: 10 Sätze Lat, 8 Sätze seitliche Schulter (3×/Wo.), obere Brust & kompakter Unterkörper ohne Ballast."
        ),
        SplitOption(
            code = "PPL_UL_5X",
            shortLabel = "PPL / OK / UK (5T)",
            title = "Push / Pull / Legs / Ober / Unter",
            daysPerWeek = 5,
            dayPreview = "Push • Pull • Legs • Oberkörper • Unterkörper",
            description = "5 Tage Hypertrophie-Split für hohes Volumen."
        ),
        SplitOption(
            code = "PPL_6X",
            shortLabel = "2× PPL (6T)",
            title = "2× Push / Pull / Legs (6 Tage)",
            daysPerWeek = 6,
            dayPreview = "Push A • Pull A • Legs A • Push B • Pull B • Legs B",
            description = "6 Einheiten pro Woche – maximale Frequenz & Volumen."
        )
    )

    val dayFilterOptions: List<Int> = listOf(0, 2, 3, 4, 5, 6)

    fun findByCode(code: String): SplitOption {
        return allSplits.firstOrNull { it.code == code } ?: allSplits.first { it.code == "GK_3X" }
    }

    fun displayNameFor(code: String): String = findByCode(code).title

    fun shortLabelFor(code: String): String = findByCode(code).shortLabel

    fun templatesForSplit(splitCode: String): List<WorkoutTemplateEntity> {
        return when (splitCode) {
            "GK_2X" -> buildGk2x()
            "UL_4X" -> buildUpperLower4x()
            "PPL_UL_5X" -> buildPplUl5x()
            "PPL_6X" -> buildPpl6x()
            else -> emptyList()
        }
    }

    fun extraSplitTemplates(): List<WorkoutTemplateEntity> {
        return buildGk2x() + buildUpperLower4x() + buildPplUl5x() + buildPpl6x()
    }

    private fun tmpl(
        split: String,
        dayCode: String,
        dayTitle: String,
        order: Int,
        name: String,
        muscle: String,
        sets: Int,
        repMin: Int,
        repMax: Int,
        step: Float = 2.5f
    ): WorkoutTemplateEntity = WorkoutTemplateEntity(
        splitType = split,
        dayCode = dayCode,
        dayTitle = dayTitle,
        exerciseName = name,
        muscleGroup = muscle,
        targetSets = sets,
        repMin = repMin,
        repMax = repMax,
        unit = "kg",
        weightStep = step,
        setupNote = "",
        orderIndex = order
    )

    private fun buildGk2x(): List<WorkoutTemplateEntity> = listOf(
        // Tag 1 - GK A
        tmpl("GK_2X", "1", "Tag 1 – Ganzkörper A", 1, "Kniebeugen (Langhantel)", "Quads", 3, 6, 8),
        tmpl("GK_2X", "1", "Tag 1 – Ganzkörper A", 2, "Schrägbankdrücken (Kurzhantel)", "Obere Brust", 3, 6, 8),
        tmpl("GK_2X", "1", "Tag 1 – Ganzkörper A", 3, "Breiter Latzug (Kabelzug)", "Latissimus", 3, 8, 10),
        tmpl("GK_2X", "1", "Tag 1 – Ganzkörper A", 4, "Beinbeugen (Sitzend, Maschine)", "Hamstrings", 3, 10, 12),
        tmpl("GK_2X", "1", "Tag 1 – Ganzkörper A", 5, "Seitheben (Kurzhantel)", "Seitliche Schulter", 3, 12, 15, 1.25f),
        tmpl("GK_2X", "1", "Tag 1 – Ganzkörper A", 6, "Overhead Trizeps-Extension (Kabelzug)", "Trizeps", 2, 10, 12),
        tmpl("GK_2X", "1", "Tag 1 – Ganzkörper A", 7, "Hammer Curls (Kurzhantel)", "Bizeps", 2, 10, 12, 1.25f),
        // Tag 2 - GK B
        tmpl("GK_2X", "2", "Tag 2 – Ganzkörper B", 1, "Rumänisches Kreuzheben (Langhantel)", "Hamstrings", 3, 6, 8),
        tmpl("GK_2X", "2", "Tag 2 – Ganzkörper B", 2, "Flachbankdrücken (Langhantel)", "Brust", 3, 6, 8),
        tmpl("GK_2X", "2", "Tag 2 – Ganzkörper B", 3, "Sitzendes Rudern (Enger Griff, Kabelzug)", "Oberer Rücken", 3, 8, 10),
        tmpl("GK_2X", "2", "Tag 2 – Ganzkörper B", 4, "Beinpresse", "Quads", 3, 8, 10, 5.0f),
        tmpl("GK_2X", "2", "Tag 2 – Ganzkörper B", 5, "Schulterdrücken (Kurzhantel)", "Vordere Schulter", 2, 8, 10),
        tmpl("GK_2X", "2", "Tag 2 – Ganzkörper B", 6, "Reverse Butterfly (Maschine)", "Hintere Schulter", 2, 12, 15),
        tmpl("GK_2X", "2", "Tag 2 – Ganzkörper B", 7, "Wadenheben (Stehend)", "Waden", 3, 10, 15)
    )

    private fun buildUpperLower4x(): List<WorkoutTemplateEntity> = listOf(
        // Tag 1 - Oberkoerper A (17 Saetze: Obere Brust, Lat-Breite, Schulterkappen, Arm-Supersatz)
        tmpl("UL_4X", "1", "Tag 1 – Oberkörper A", 1, "Schrägbankdrücken (Kurzhantel)", "Obere Brust", 3, 6, 8),
        tmpl("UL_4X", "1", "Tag 1 – Oberkörper A", 2, "Breiter Latzug (Kabelzug)", "Latissimus", 3, 8, 10),
        tmpl("UL_4X", "1", "Tag 1 – Oberkörper A", 3, "Seitheben (Kabelzug)", "Seitliche Schulter", 3, 12, 15, 1.25f),
        tmpl("UL_4X", "1", "Tag 1 – Oberkörper A", 4, "Brustgestütztes Rudern (Breit, Maschine)", "Oberer Rücken", 2, 8, 10),
        tmpl("UL_4X", "1", "Tag 1 – Oberkörper A", 5, "Kabel-Pullover / Überzüge (Kabelzug)", "Latissimus", 2, 10, 12),
        tmpl("UL_4X", "1", "Tag 1 – Oberkörper A", 6, "Overhead Trizeps-Extension (Kabelzug)", "Trizeps", 2, 10, 12),
        tmpl("UL_4X", "1", "Tag 1 – Oberkörper A", 7, "Hammer Curls (Kurzhantel)", "Bizeps", 2, 10, 12, 1.25f),

        // Tag 2 - Unterkoerper A (12 Saetze: Quads, Hamstrings, Waden + 3. Seitheben-Reiz)
        tmpl("UL_4X", "2", "Tag 2 – Unterkörper A", 1, "Kniebeugen (Langhantel)", "Quads", 3, 6, 8),
        tmpl("UL_4X", "2", "Tag 2 – Unterkörper A", 2, "Beinbeugen (Sitzend, Maschine)", "Hamstrings", 3, 10, 12),
        tmpl("UL_4X", "2", "Tag 2 – Unterkörper A", 3, "Beinstrecker (Maschine)", "Quads", 2, 10, 12),
        tmpl("UL_4X", "2", "Tag 2 – Unterkörper A", 4, "Wadenheben (Stehend)", "Waden", 2, 10, 15),
        tmpl("UL_4X", "2", "Tag 2 – Unterkörper A", 5, "Seitheben (Kurzhantel)", "Seitliche Schulter", 2, 12, 15, 1.25f),

        // Tag 3 - Oberkoerper B (17 Saetze: Schultern frisch am Start, Lat-Tiefe, Haltung, Arme)
        tmpl("UL_4X", "3", "Tag 3 – Oberkörper B", 1, "Seitheben (Kabelzug)", "Seitliche Schulter", 3, 12, 15, 1.25f),
        tmpl("UL_4X", "3", "Tag 3 – Oberkörper B", 2, "Latzug (Enger Griff, Kabelzug)", "Latissimus", 3, 8, 10),
        tmpl("UL_4X", "3", "Tag 3 – Oberkörper B", 3, "Brustpresse (Maschine)", "Brust", 2, 8, 12),
        tmpl("UL_4X", "3", "Tag 3 – Oberkörper B", 4, "Enges Kabelrudern (Tief zur Hüfte)", "Latissimus", 2, 8, 10),
        tmpl("UL_4X", "3", "Tag 3 – Oberkörper B", 5, "Reverse Butterfly (Maschine)", "Hintere Schulter", 3, 12, 15),
        tmpl("UL_4X", "3", "Tag 3 – Oberkörper B", 6, "Trizepsdrücken (Seil, Kabelzug)", "Trizeps", 2, 10, 12),
        tmpl("UL_4X", "3", "Tag 3 – Oberkörper B", 7, "Bizeps Curls (Schrägbank, Kurzhantel)", "Bizeps", 2, 10, 12, 1.25f),

        // Tag 4 - Unterkoerper B (12 Saetze: Hintere Kette, Beinpresse, Waden, gerader Bauch)
        tmpl("UL_4X", "4", "Tag 4 – Unterkörper B", 1, "Rumänisches Kreuzheben (Langhantel)", "Hamstrings", 3, 6, 8),
        tmpl("UL_4X", "4", "Tag 4 – Unterkörper B", 2, "Beinpresse", "Quads", 3, 8, 10, 5.0f),
        tmpl("UL_4X", "4", "Tag 4 – Unterkörper B", 3, "Beinbeugen (Liegend, Maschine)", "Hamstrings", 2, 10, 12),
        tmpl("UL_4X", "4", "Tag 4 – Unterkörper B", 4, "Wadenheben (Sitzend)", "Waden", 2, 12, 15),
        tmpl("UL_4X", "4", "Tag 4 – Unterkörper B", 5, "Cable Crunches (Kabelzug)", "Bauch", 2, 10, 12)
    )

    private fun buildPplUl5x(): List<WorkoutTemplateEntity> = listOf(
        // Tag 1 - Push
        tmpl("PPL_UL_5X", "1", "Tag 1 – Push", 1, "Schrägbankdrücken (Kurzhantel)", "Obere Brust", 3, 6, 8),
        tmpl("PPL_UL_5X", "1", "Tag 1 – Push", 2, "Flachbankdrücken (Langhantel)", "Brust", 3, 6, 8),
        tmpl("PPL_UL_5X", "1", "Tag 1 – Push", 3, "Schulterdrücken (Kurzhantel)", "Vordere Schulter", 3, 8, 10),
        tmpl("PPL_UL_5X", "1", "Tag 1 – Push", 4, "Seitheben (Kurzhantel)", "Seitliche Schulter", 3, 12, 15, 1.25f),
        tmpl("PPL_UL_5X", "1", "Tag 1 – Push", 5, "Overhead Trizeps-Extension (Kabelzug)", "Trizeps", 3, 10, 12),

        // Tag 2 - Pull
        tmpl("PPL_UL_5X", "2", "Tag 2 – Pull", 1, "Breiter Latzug (Kabelzug)", "Latissimus", 3, 8, 10),
        tmpl("PPL_UL_5X", "2", "Tag 2 – Pull", 2, "Brustgestütztes Rudern (Maschine)", "Oberer Rücken", 3, 8, 10),
        tmpl("PPL_UL_5X", "2", "Tag 2 – Pull", 3, "Latzug (Enger Griff, Kabelzug)", "Latissimus", 2, 8, 10),
        tmpl("PPL_UL_5X", "2", "Tag 2 – Pull", 4, "Reverse Butterfly (Maschine)", "Hintere Schulter", 3, 12, 15),
        tmpl("PPL_UL_5X", "2", "Tag 2 – Pull", 5, "Bizeps Curls (Schrägbank, Kurzhantel)", "Bizeps", 3, 10, 12, 1.25f),
        tmpl("PPL_UL_5X", "2", "Tag 2 – Pull", 6, "Hammer Curls (Kurzhantel)", "Bizeps", 2, 10, 12, 1.25f),

        // Tag 3 - Legs
        tmpl("PPL_UL_5X", "3", "Tag 3 – Legs", 1, "Kniebeugen (Langhantel)", "Quads", 3, 6, 8),
        tmpl("PPL_UL_5X", "3", "Tag 3 – Legs", 2, "Rumänisches Kreuzheben (Langhantel)", "Hamstrings", 3, 8, 10),
        tmpl("PPL_UL_5X", "3", "Tag 3 – Legs", 3, "Beinstrecker (Maschine)", "Quads", 3, 10, 12),
        tmpl("PPL_UL_5X", "3", "Tag 3 – Legs", 4, "Beinbeugen (Sitzend, Maschine)", "Hamstrings", 2, 10, 12),
        tmpl("PPL_UL_5X", "3", "Tag 3 – Legs", 5, "Wadenheben (Stehend)", "Waden", 3, 10, 15),

        // Tag 4 - Oberkoerper
        tmpl("PPL_UL_5X", "4", "Tag 4 – Oberkörper", 1, "Brustpresse (Maschine)", "Brust", 3, 8, 10),
        tmpl("PPL_UL_5X", "4", "Tag 4 – Oberkörper", 2, "Klimmzüge", "Latissimus", 3, 6, 10),
        tmpl("PPL_UL_5X", "4", "Tag 4 – Oberkörper", 3, "Butterfly (Maschine)", "Brust", 2, 10, 12),
        tmpl("PPL_UL_5X", "4", "Tag 4 – Oberkörper", 4, "Sitzendes Rudern (Enger Griff, Kabelzug)", "Oberer Rücken", 3, 8, 10),
        tmpl("PPL_UL_5X", "4", "Tag 4 – Oberkörper", 5, "Seitheben (Kabelzug)", "Seitliche Schulter", 3, 12, 15, 1.25f),
        tmpl("PPL_UL_5X", "4", "Tag 4 – Oberkörper", 6, "Trizepsdrücken (Seil, Kabelzug)", "Trizeps", 3, 10, 12),
        tmpl("PPL_UL_5X", "4", "Tag 4 – Oberkörper", 7, "Preacher Curls (SZ-Stange)", "Bizeps", 2, 10, 12),

        // Tag 5 - Unterkoerper
        tmpl("PPL_UL_5X", "5", "Tag 5 – Unterkörper", 1, "Beinpresse", "Quads", 3, 8, 10, 5.0f),
        tmpl("PPL_UL_5X", "5", "Tag 5 – Unterkörper", 2, "Beinbeugen (Liegend, Maschine)", "Hamstrings", 3, 10, 12),
        tmpl("PPL_UL_5X", "5", "Tag 5 – Unterkörper", 3, "Bulgarian Split Squats (Kurzhantel)", "Quads", 2, 8, 10),
        tmpl("PPL_UL_5X", "5", "Tag 5 – Unterkörper", 4, "Hip Thrust (Langhantel)", "Glutes / Unterer Rücken", 3, 8, 10),
        tmpl("PPL_UL_5X", "5", "Tag 5 – Unterkörper", 5, "Wadenheben (Sitzend)", "Waden", 3, 12, 15)
    )

    private fun buildPpl6x(): List<WorkoutTemplateEntity> = listOf(
        // Tag 1 - Push A
        tmpl("PPL_6X", "1", "Tag 1 – Push A", 1, "Flachbankdrücken (Langhantel)", "Brust", 3, 6, 8),
        tmpl("PPL_6X", "1", "Tag 1 – Push A", 2, "Schrägbankdrücken (Kurzhantel)", "Obere Brust", 3, 8, 10),
        tmpl("PPL_6X", "1", "Tag 1 – Push A", 3, "Seitheben (Kurzhantel)", "Seitliche Schulter", 3, 12, 15, 1.25f),
        tmpl("PPL_6X", "1", "Tag 1 – Push A", 4, "Overhead Trizeps-Extension (Kabelzug)", "Trizeps", 3, 10, 12),

        // Tag 2 - Pull A
        tmpl("PPL_6X", "2", "Tag 2 – Pull A", 1, "Breiter Latzug (Kabelzug)", "Latissimus", 3, 8, 10),
        tmpl("PPL_6X", "2", "Tag 2 – Pull A", 2, "Brustgestütztes Rudern (Maschine)", "Oberer Rücken", 3, 8, 10),
        tmpl("PPL_6X", "2", "Tag 2 – Pull A", 3, "Reverse Butterfly (Maschine)", "Hintere Schulter", 3, 12, 15),
        tmpl("PPL_6X", "2", "Tag 2 – Pull A", 4, "Bizeps Curls (Schrägbank, Kurzhantel)", "Bizeps", 3, 10, 12, 1.25f),

        // Tag 3 - Legs A
        tmpl("PPL_6X", "3", "Tag 3 – Legs A", 1, "Kniebeugen (Langhantel)", "Quads", 3, 6, 8),
        tmpl("PPL_6X", "3", "Tag 3 – Legs A", 2, "Rumänisches Kreuzheben (Langhantel)", "Hamstrings", 3, 8, 10),
        tmpl("PPL_6X", "3", "Tag 3 – Legs A", 3, "Beinstrecker (Maschine)", "Quads", 3, 10, 12),
        tmpl("PPL_6X", "3", "Tag 3 – Legs A", 4, "Wadenheben (Stehend)", "Waden", 3, 10, 15),

        // Tag 4 - Push B
        tmpl("PPL_6X", "4", "Tag 4 – Push B", 1, "Schulterdrücken (Kurzhantel)", "Vordere Schulter", 3, 8, 10),
        tmpl("PPL_6X", "4", "Tag 4 – Push B", 2, "Butterfly (Maschine)", "Brust", 3, 10, 12),
        tmpl("PPL_6X", "4", "Tag 4 – Push B", 3, "Seitheben (Kabelzug)", "Seitliche Schulter", 3, 12, 15, 1.25f),
        tmpl("PPL_6X", "4", "Tag 4 – Push B", 4, "Trizepsdrücken (Seil, Kabelzug)", "Trizeps", 3, 10, 12),

        // Tag 5 - Pull B
        tmpl("PPL_6X", "5", "Tag 5 – Pull B", 1, "Klimmzüge", "Latissimus", 3, 6, 10),
        tmpl("PPL_6X", "5", "Tag 5 – Pull B", 2, "Sitzendes Rudern (Enger Griff, Kabelzug)", "Oberer Rücken", 3, 8, 10),
        tmpl("PPL_6X", "5", "Tag 5 – Pull B", 3, "Face Pulls (Kabelzug)", "Hintere Schulter", 3, 12, 15),
        tmpl("PPL_6X", "5", "Tag 5 – Pull B", 4, "Hammer Curls (Kurzhantel)", "Bizeps", 3, 10, 12, 1.25f),

        // Tag 6 - Legs B
        tmpl("PPL_6X", "6", "Tag 6 – Legs B", 1, "Beinpresse", "Quads", 3, 8, 10, 5.0f),
        tmpl("PPL_6X", "6", "Tag 6 – Legs B", 2, "Beinbeugen (Liegend, Maschine)", "Hamstrings", 3, 10, 12),
        tmpl("PPL_6X", "6", "Tag 6 – Legs B", 3, "Hip Thrust (Langhantel)", "Glutes / Unterer Rücken", 3, 8, 10),
        tmpl("PPL_6X", "6", "Tag 6 – Legs B", 4, "Wadenheben (Sitzend)", "Waden", 3, 12, 15)
    )
}
