package com.apexfit.app

import com.apexfit.app.data.SeedData
import com.apexfit.app.domain.ExercisePhotos
import com.apexfit.app.domain.SplitPresetCatalog
import java.io.File
import org.junit.Test

class ExercisePhotosTest {
    private val src = File("src/main/assets")
    private val catalog = ExercisePhotos(src.resolve("exercise-photos.tsv").readLines())
    private val search = ExercisePhotos.searchRows(src.resolve("exercise-search.tsv").readLines())
    private fun id(name: String) = catalog.find(name)?.id

    @Test fun allReviewedPairsHaveUniqueSourcesAndAliases() {
        check(catalog.entries.size >= 119)
        check(catalog.entries.distinctBy { it.id }.size == catalog.entries.size)
        catalog.entries.forEach { row ->
            check(search.count { it.id == row.id } == 1) { row.id }
            row.aliases.forEach { check(id(it) == row.id) { it } }
        }
    }

    @Test fun distinguishSimilarExercises() {
        check(id("Schraegbankdruecken (Kurzhantel)") == "Incline_Dumbbell_Press")
        check(id("Bizeps Curls (Schrägbank, Kurzhantel)") == "Incline_Dumbbell_Curl")
        check(id("Schrägbank-Fly Kurzhantel") == "Incline_Dumbbell_Flyes")
        check(id("Latzug (Enger Griff, Kabelzug)") == "Close-Grip_Front_Lat_Pulldown")
        check(id("Breiter Latzug (Kabelzug)") == "Wide-Grip_Lat_Pulldown")
        check(id("Sitzender Beinbeuger") == "Seated_Leg_Curl")
        check(id("Beinbeugen (Liegend, Maschine)") == "Lying_Leg_Curls")
        check(id("Wadenheben an der Beinpresse") == "Calf_Press_On_The_Leg_Press_Machine")
        check(id("Beinpresse") == "Leg_Press")
        check(id("Unterarmstütz") == "Plank")
    }

    @Test fun noGuessingForMissingVariants() {
        for (name in listOf("Hip Thrust Maschine", "Seitliches Beinheben im Liegen",
            "Kabel-Abduktion stehend", "Reverse Pec Deck einarmig", "Copenhagen Plank (Gewichtet)",
            "Seitheben Maschine", "RDL Kurzhantel", "Bulgarian Split Squat Multipresse", "Brust", "")) {
            check(id(name) == null) { name }
        }
    }

    @Test fun checkEveryPresetIncludingLegacyNames() {
        val knownMissing = setOf("Cable Flys (Mitte)", "Kelso Shrugs (Rudermaschine)",
            "Beinpresse sitzend", "Einbeinige Beinpresse Maschine", "Recline / Sigma Curl Kurzhantel", "African Curl")
        val exercises = SeedData.defaultWorkoutTemplates() + SplitPresetCatalog.extraSplitTemplates()
        val missing = exercises.map { it.exerciseName }.filter { id(it) == null }.toSet()
        check(missing == knownMissing) { missing }
        check(SplitPresetCatalog.templatesForSplit("UL_4X").all { id(it.exerciseName) != null })
    }

    @Test fun reviewedMotionOrderAndSearchAreIndependent() {
        check(catalog.find("Face Pulls")?.start == 1)
        check(catalog.find("Latzug V Griff")?.start == 1)
        check(catalog.find("Reverse Butterfly Maschine")?.start == 0)
        check(catalog.find("Butterfly Maschine")?.start == 1)
        check(catalog.search(search, "liegend Beinbeuger", "Hamstrings", null).first().id == "Lying_Leg_Curls")
        check(catalog.search(search, "cable crunch", "Bauch", null).first().id == "Cable_Crunch")
        check(catalog.search(search, "seitheben", "Seitliche Schulter", null).isNotEmpty())
        check(id("Seitheben") == null)
    }
}
