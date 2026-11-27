package com.apexfit.app.data

object SeedData {

    val allMuscleGroups = listOf(
        "Obere Brust",
        "Brust",
        "Latissimus",
        "Oberer Rücken",
        "Hintere Schulter",
        "Seitliche Schulter",
        "Vordere Schulter",
        "Quads",
        "Hamstrings",
        "Glutes / Unterer Rücken",
        "Adduktoren",
        "Abduktoren",
        "Waden",
        "Bizeps",
        "Trizeps"
    )

    val mealCategories = listOf(
        "BREAKFAST" to "Frühstück",
        "LUNCH" to "Mittag",
        "DINNER" to "Abend",
        "SNACK" to "Snack",
        "PRE_WORKOUT" to "Pre-Workout"
    )

    val splitDisplayNames = mapOf(
        "UL_GK" to "Upper / Lower / GK",
        "PPL" to "Push / Pull / Legs",
        "PP_GK" to "Push / Pull / GK",
        "GK_3X" to "3x Ganzkörper (A/B/C)"
    )

    fun visualTypeForMuscle(muscleGroup: String): String = when (muscleGroup) {
        "Obere Brust", "Brust", "Vordere Schulter" -> "PRESS"
        "Latissimus" -> "PULL_VERT"
        "Oberer Rücken", "Hintere Schulter" -> "ROW"
        "Seitliche Schulter" -> "LATERAL"
        "Quads" -> "SQUAT"
        "Hamstrings", "Glutes / Unterer Rücken" -> "HINGE"
        "Adduktoren", "Abduktoren" -> "HIP"
        "Waden" -> "CALF"
        "Bizeps" -> "CURL"
        "Trizeps" -> "TRICEPS"
        else -> "PRESS"
    }

    fun defaultInstructionsFor(name: String, muscleGroup: String): String {
        return when {
            name.contains("Schrägbank", true) || name.contains("Incline", true) ->
                "1. Bank auf 30° einstellen, Schulterblätter nach hinten-unten fixieren.\n2. Gewicht kontrolliert (2–3 Sek.) Richtung obere Brust absenken, Ellenbogen ca. 45° angewinkelt.\n3. Explosiv nach oben drücken, ohne die Schultern nach vorne zu schieben."
            name.contains("Flachbank", true) || name.contains("Brustpresse", true) ->
                "1. Füße fest am Boden, leichte natürliche Brücke, Schulterblätter stabil zusammenziehen.\n2. Kontrolliert bis zur vollen Brustdehnung absenken.\n3. Sauber aus der Brust nach oben/vorne drücken, oben kurz spannen."
            name.contains("Fly", true) || name.contains("Butterfly", true) ->
                "1. Brust stolz herausstrecken, Arme mit leichter, fester Beugung im Ellenbogen halten.\n2. Kontrolliert in die tiefe Dehnung öffnen.\n3. Die Oberarme bogenförmig vor der Brust zusammenführen und 1 Sek. anspannen."
            name.contains("Klimmzüge", true) || name.contains("Latzug", true) ->
                "1. Brust leicht zur Stange anheben, Schultern vor dem Zug aktiv nach unten senken.\n2. Ellenbogen eng nach unten Richtung Hüfte ziehen – nicht aus dem Bizeps reißen.\n3. Kontrolliert ganz nach oben in den vollen Lat-Stretch zurücklassen."
            name.contains("Überzüge", true) || name.contains("Pullover", true) ->
                "1. Leicht vorgebeugt stehen, Arme fast gestreckt halten.\n2. Griff im Bogen über den Latissimus Richtung Oberschenkel ziehen.\n3. Langsam bis über Kopfhöhe in den Stretch zurückführen."
            name.contains("Kelso", true) ->
                "1. Brust fest ans Polster, Arme bleiben die gesamte Bewegung über gestreckt.\n2. Nur die Schulterblätter maximal nach hinten-innen zusammenziehen (Retraktion) und 1 Sek. halten.\n3. Schulterblätter wieder ganz nach vorne in die Dehnung gleiten lassen."
            name.contains("Rudern", true) || name.contains("Row", true) ->
                "1. Rumpf stabil halten, kein Schwung aus dem unteren Rücken.\n2. Ellenbogen gezielt nach hinten führen, Schulterblätter am Ende sauber zusammenziehen.\n3. Kontrolliert zurück in die volle Dehnung des oberen Rückens."
            name.contains("Reverse Butterfly", true) || name.contains("Face Pull", true) || name.contains("Rear Delt", true) || name.contains("Vorgebeugtes Seitheben", true) ->
                "1. Schultern tief halten (nicht zu den Ohren ziehen).\n2. Arme nach hinten-außen führen, Fokus liegt auf der hinteren Schulter.\n3. Am Endpunkt kurz stoppen und langsam wieder absenken."
            name.contains("Seitheben", true) || name.contains("Lateral", true) ->
                "1. Leicht nach vorne gebeugt (ca. 10°), Arme in der Schulterblattebene leicht vor dem Körper.\n2. Seitlich bis auf Schulterhöhe anheben – Handgelenk bleibt neutral.\n3. Langsam gegen die Schwerkraft/Kabelzug zurückführen."
            name.contains("Schulterdrücken", true) || name.contains("Overhead Press", true) || name.contains("Schulterpresse", true) ->
                "1. Rumpf fest anspannen, Ellenbogen leicht vor dem Körper (ca. 30° nach innen).\n2. Gewicht kontrolliert bis auf Kinn-/Ohrhöhe absenken.\n3. Senkrecht nach oben drücken, ohne ins Hohlkreuz zu fallen."
            name.contains("Bulgarian", true) ->
                "1. Hinteren Fuß entspannt ablegen, Oberkörper leicht nach vorne neigen für mehr Balance.\n2. Knie kontrolliert tief nach vorne-unten führen, Gewicht liegt auf dem vorderen Fuß.\n3. Kraftvoll über die ganze vordere Fußsohle nach oben drücken."
            name.contains("Beinpresse", true) || name.contains("Hack Squat", true) || name.contains("Kniebeuge", true) ->
                "1. Füße schulterbreit (bei Sumo weiter & Zehen leicht auswärts), Rumpf fest unter Spannung.\n2. Tief und kontrolliert absenken, Knie folgen der Fußspitzen-Richtung.\n3. Sauber und kraftvoll hochdrücken, Knie oben nicht hart durchschlagen."
            name.contains("Beinstrecker", true) ->
                "1. Polster knapp über dem Sprunggelenk, Rücken und Hüfte fest im Sitz fixieren.\n2. Beine vollständig strecken und den Quadrizeps oben 1 Sek. maximal anspannen.\n3. Langsam über 2–3 Sekunden absenken."
            name.contains("Rumänisches", true) || name.contains("RDL", true) ->
                "1. Knie minimal gebeugt fixieren, Stange/Hanteln eng an den Oberschenkeln führen.\n2. Hüfte weit nach hinten schieben, Rücken bleibt absolut gerade, bis ein starker Zug in den Hamstrings entsteht.\n3. Hüfte kraftvoll nach vorne drücken, um wieder aufrecht zu stehen."
            name.contains("Beinbeugen", true) ->
                "1. Knie exakt auf Höhe der Drehachse einstellen, Oberschenkel fest fixieren.\n2. Fersen kraftvoll bis zur vollen Beugung ziehen.\n3. Langsam bis fast in die volle Streckung zurücklassen."
            name.contains("Hyperextension", true) || name.contains("Hip Thrust", true) || name.contains("Glute", true) ->
                "1. Fokus auf aktive Hüftstreckung aus dem Gesäß, nicht aus überstrecktem Hohlkreuz.\n2. Oben das Gesäß 1 Sek. bewusst fest anspannen.\n3. Langsam und kontrolliert zurück in die Dehnung."
            name.contains("Adduktion", true) || name.contains("Abduktion", true) || name.contains("Copenhagen", true) ->
                "1. Aufrecht und stabil sitzen/liegen, Bewegung erfolgt rein aus der Hüfte.\n2. Kontrolliert in den vollen Bewegungsradius gehen und am Endpunkt 1 Sek. halten.\n3. Kein Abfedern am Umkehrpunkt."
            name.contains("Waden", true) ->
                "1. Ganz tief in die maximale Dehnung der Achillessehne absenken und unten 1–2 Sek. pausieren (nimmt den Feder-Effekt raus).\n2. Kraftvoll so hoch wie möglich auf die Fußballen drücken.\n3. Oben kurz halten und wieder langsam absenken."
            name.contains("Curl", true) ->
                "1. Oberarme stabil am Körper (bzw. beim Recline/Sigma Curl leicht hinter dem Körper für vollen Stretch).\n2. Kontrolliert ohne Schwung aus der Schulter hochcurlen.\n3. Langsam in die volle Streckung ablassen."
            name.contains("Trizeps", true) || name.contains("Dips", true) ->
                "1. Ellenbogen eng und ruhig halten (bei Overhead-Varianten volle Dehnung des langen Kopfes nutzen).\n2. Arme sauber durchstrecken und Trizeps am Ende kurz anspannen.\n3. Kontrolliert zurück in die tiefe Beugung."
            else ->
                "1. Stabile Ausgangsposition einnehmen und Zielmuskel ($muscleGroup) aktiv anspannen.\n2. Gewicht über den vollen Bewegungsradius kontrolliert absenken (2–3 Sek.).\n3. Sauber und ohne Schwung gegen den Widerstand arbeiten."
        }
    }

    fun defaultExerciseCatalog(): List<ExerciseCatalogEntity> = listOf(
        // Obere Brust
        ExerciseCatalogEntity(name = "Schrägbankdrücken Kurzhantel", muscleGroup = "Obere Brust", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f, setupNote = "Bank auf 30° einstellen"),
        ExerciseCatalogEntity(name = "Schrägbankdrücken Langhantel", muscleGroup = "Obere Brust", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Schrägbankdrücken Multipresse", muscleGroup = "Obere Brust", equipment = "Multipresse", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Incline Chest Press Maschine", muscleGroup = "Obere Brust", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Low-to-High Cable Flys", muscleGroup = "Obere Brust", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

        // Brust
        ExerciseCatalogEntity(name = "Flachbankdrücken Langhantel", muscleGroup = "Brust", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Flachbankdrücken Kurzhantel", muscleGroup = "Brust", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
        ExerciseCatalogEntity(name = "Brustpresse Maschine", muscleGroup = "Brust", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Cable Flys (Mitte)", muscleGroup = "Brust", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Butterfly / Pec Deck", muscleGroup = "Brust", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),

        // Latissimus
        ExerciseCatalogEntity(name = "Klimmzüge (Pull-ups)", muscleGroup = "Latissimus", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.25f),
        ExerciseCatalogEntity(name = "Latzug Enger Griff Kabelzug", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Latzug Breiter Griff Kabelzug", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Einarmiger Latzug Kabelzug", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Überzüge Kabelzug (Pullovers)", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),

        // Oberer Rücken
        ExerciseCatalogEntity(name = "Sitzendes Rudern V-Griff Kabelzug", muscleGroup = "Oberer Rücken", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Kelso Shrugs (Rudermaschine)", muscleGroup = "Oberer Rücken", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f, setupNote = "Arme gestreckt lassen, nur Schulterblätter retrahieren"),
        ExerciseCatalogEntity(name = "Chest-Supported T-Bar Row", muscleGroup = "Oberer Rücken", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Langhantelrudern vorgebeugt", muscleGroup = "Oberer Rücken", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Einarmiges Kurzhantelrudern", muscleGroup = "Oberer Rücken", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
        ExerciseCatalogEntity(name = "High Row Maschine", muscleGroup = "Oberer Rücken", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),

        // Hintere Schulter
        ExerciseCatalogEntity(name = "Reverse Butterfly Maschine", muscleGroup = "Hintere Schulter", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Face Pulls Kabelzug", muscleGroup = "Hintere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Vorgebeugtes Seitheben Kurzhantel", muscleGroup = "Hintere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
        ExerciseCatalogEntity(name = "Rear Delt Cable Pulls", muscleGroup = "Hintere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

        // Seitliche Schulter
        ExerciseCatalogEntity(name = "Einarmiges Seitheben Kabelzug", muscleGroup = "Seitliche Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f, setupNote = "Kabel auf Handgelenkshöhe"),
        ExerciseCatalogEntity(name = "Seitheben sitzend Kurzhantel", muscleGroup = "Seitliche Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
        ExerciseCatalogEntity(name = "Seitheben Maschine", muscleGroup = "Seitliche Schulter", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Egyptian Cable Lateral Raise", muscleGroup = "Seitliche Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

        // Vordere Schulter
        ExerciseCatalogEntity(name = "Schulterdrücken sitzend Kurzhantel", muscleGroup = "Vordere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
        ExerciseCatalogEntity(name = "Overhead Press Langhantel", muscleGroup = "Vordere Schulter", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Schulterpresse Maschine", muscleGroup = "Vordere Schulter", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),

        // Quads
        ExerciseCatalogEntity(name = "Bulgarian Split Squat Kurzhantel", muscleGroup = "Quads", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
        ExerciseCatalogEntity(name = "Beinpresse sitzend", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),
        ExerciseCatalogEntity(name = "Einbeinige Beinpresse Maschine", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Sumo-Kniebeuge Langhantel", muscleGroup = "Quads", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Hack Squat Maschine", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Beinstrecker Maschine (Leg Extension)", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),

        // Hamstrings
        ExerciseCatalogEntity(name = "Rumänisches Kreuzheben Langhantel (RDL)", muscleGroup = "Hamstrings", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Rumänisches Kreuzheben Kurzhantel", muscleGroup = "Hamstrings", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
        ExerciseCatalogEntity(name = "Beinbeugen sitzend Maschine", muscleGroup = "Hamstrings", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Beinbeugen liegend Maschine", muscleGroup = "Hamstrings", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),

        // Glutes / Unterer Rücken
        ExerciseCatalogEntity(name = "Hyperextension Gewichtet", muscleGroup = "Glutes / Unterer Rücken", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Hip Thrust Langhantel", muscleGroup = "Glutes / Unterer Rücken", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Glute Kickbacks Kabelzug", muscleGroup = "Glutes / Unterer Rücken", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

        // Adduktoren
        ExerciseCatalogEntity(name = "Hüftadduktion Maschine", muscleGroup = "Adduktoren", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Kabel-Adduktion stehend", muscleGroup = "Adduktoren", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Copenhagen Plank (Gewichtet)", muscleGroup = "Adduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),

        // Abduktoren
        ExerciseCatalogEntity(name = "Hüftabduktion Maschine", muscleGroup = "Abduktoren", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Kabel-Abduktion stehend", muscleGroup = "Abduktoren", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

        // Waden
        ExerciseCatalogEntity(name = "Wadenheben stehend Kurzhantel", muscleGroup = "Waden", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
        ExerciseCatalogEntity(name = "Wadenheben stehend Maschine", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),
        ExerciseCatalogEntity(name = "Wadenheben sitzend Maschine", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Wadenheben in der Beinpresse", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),

        // Bizeps
        ExerciseCatalogEntity(name = "Recline / Sigma Curl Kurzhantel", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f, setupNote = "Bank auf 45° für vollen Stretch"),
        ExerciseCatalogEntity(name = "African Curl", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
        ExerciseCatalogEntity(name = "Hammer Curls Kurzhantel", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
        ExerciseCatalogEntity(name = "Kabelcurls SZ-Stange", muscleGroup = "Bizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Preacher Curls Maschine", muscleGroup = "Bizeps", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),

        // Trizeps
        ExerciseCatalogEntity(name = "Trizepsdrücken Kabel (Pushdowns)", muscleGroup = "Trizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Overhead Trizeps Extensions Kabel", muscleGroup = "Trizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
        ExerciseCatalogEntity(name = "Trizepsdrücken Kurzhantel", muscleGroup = "Trizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
        ExerciseCatalogEntity(name = "Trizepsdrücken Maschine", muscleGroup = "Trizeps", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
        ExerciseCatalogEntity(name = "Trizeps-Dips", muscleGroup = "Trizeps", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f)
    ).map {
        it.copy(
            instructions = defaultInstructionsFor(it.name, it.muscleGroup),
            visualType = visualTypeForMuscle(it.muscleGroup)
        )
    }

    fun defaultWorkoutTemplates(): List<WorkoutTemplateEntity> {
        val list = mutableListOf<WorkoutTemplateEntity>()
        fun add(
            split: String, day: String, title: String, ex: String, muscle: String,
            unit: String = "kg", step: Float = 2.5f, sets: Int = 2, min: Int = 6, max: Int = 9, idx: Int
        ) {
            list.add(
                WorkoutTemplateEntity(
                    splitType = split, dayCode = day, dayTitle = title, exerciseName = ex,
                    muscleGroup = muscle, targetSets = sets, repMin = min, repMax = max,
                    unit = unit, weightStep = step, orderIndex = idx
                )
            )
        }

        // 1. UPPER / LOWER / GANZKÖRPER
        add("UL_GK", "1", "Tag 1 – Upper", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 1)
        add("UL_GK", "1", "Tag 1 – Upper", "Latzug Enger Griff Kabelzug", "Latissimus", "lbs", 5.0f, 2, 6, 9, 2)
        add("UL_GK", "1", "Tag 1 – Upper", "Sitzendes Rudern V-Griff Kabelzug", "Oberer Rücken", "lbs", 5.0f, 2, 6, 10, 3)
        add("UL_GK", "1", "Tag 1 – Upper", "Schulterdrücken sitzend Kurzhantel", "Vordere Schulter", "kg", 2.0f, 2, 6, 9, 4)
        add("UL_GK", "1", "Tag 1 – Upper", "Reverse Butterfly Maschine", "Hintere Schulter", "lbs", 5.0f, 2, 8, 12, 5)
        add("UL_GK", "1", "Tag 1 – Upper", "Recline / Sigma Curl Kurzhantel", "Bizeps", "kg", 1.0f, 2, 7, 10, 6)
        add("UL_GK", "1", "Tag 1 – Upper", "Trizepsdrücken Kabel (Pushdowns)", "Trizeps", "lbs", 2.5f, 2, 8, 12, 7)

        add("UL_GK", "2", "Tag 2 – Lower", "Rumänisches Kreuzheben Langhantel (RDL)", "Hamstrings", "kg", 2.5f, 2, 6, 9, 1)
        add("UL_GK", "2", "Tag 2 – Lower", "Bulgarian Split Squat Kurzhantel", "Quads", "kg", 2.0f, 2, 6, 9, 2)
        add("UL_GK", "2", "Tag 2 – Lower", "Beinpresse sitzend", "Quads", "lbs", 10.0f, 2, 8, 10, 3)
        add("UL_GK", "2", "Tag 2 – Lower", "Beinbeugen sitzend Maschine", "Hamstrings", "lbs", 5.0f, 2, 8, 12, 4)
        add("UL_GK", "2", "Tag 2 – Lower", "Hüftadduktion Maschine", "Adduktoren", "lbs", 5.0f, 2, 8, 12, 5)
        add("UL_GK", "2", "Tag 2 – Lower", "Wadenheben stehend Kurzhantel", "Waden", "kg", 2.0f, 2, 8, 12, 6)

        add("UL_GK", "3", "Tag 3 – Ganzkörper", "Sumo-Kniebeuge Langhantel", "Quads", "kg", 2.5f, 2, 6, 9, 1)
        add("UL_GK", "3", "Tag 3 – Ganzkörper", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 2)
        add("UL_GK", "3", "Tag 3 – Ganzkörper", "Klimmzüge (Pull-ups)", "Latissimus", "kg", 1.25f, 2, 6, 9, 3)
        add("UL_GK", "3", "Tag 3 – Ganzkörper", "Kelso Shrugs (Rudermaschine)", "Oberer Rücken", "lbs", 5.0f, 2, 8, 12, 4)
        add("UL_GK", "3", "Tag 3 – Ganzkörper", "Einarmiges Seitheben Kabelzug", "Seitliche Schulter", "lbs", 2.5f, 2, 8, 12, 5)
        add("UL_GK", "3", "Tag 3 – Ganzkörper", "Overhead Trizeps Extensions Kabel", "Trizeps", "lbs", 2.5f, 2, 8, 12, 6)
        add("UL_GK", "3", "Tag 3 – Ganzkörper", "African Curl", "Bizeps", "kg", 1.0f, 2, 7, 10, 7)

        // 2. PUSH / PULL / LEGS
        add("PPL", "1", "Tag 1 – Push", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 1)
        add("PPL", "1", "Tag 1 – Push", "Brustpresse Maschine", "Brust", "lbs", 5.0f, 2, 6, 10, 2)
        add("PPL", "1", "Tag 1 – Push", "Schulterdrücken sitzend Kurzhantel", "Vordere Schulter", "kg", 2.0f, 2, 6, 9, 3)
        add("PPL", "1", "Tag 1 – Push", "Einarmiges Seitheben Kabelzug", "Seitliche Schulter", "lbs", 2.5f, 2, 8, 12, 4)
        add("PPL", "1", "Tag 1 – Push", "Trizeps-Dips", "Trizeps", "kg", 2.5f, 2, 6, 10, 5)
        add("PPL", "1", "Tag 1 – Push", "Overhead Trizeps Extensions Kabel", "Trizeps", "lbs", 2.5f, 2, 8, 12, 6)

        add("PPL", "2", "Tag 2 – Pull", "Klimmzüge (Pull-ups)", "Latissimus", "kg", 1.25f, 2, 6, 9, 1)
        add("PPL", "2", "Tag 2 – Pull", "Sitzendes Rudern V-Griff Kabelzug", "Oberer Rücken", "lbs", 5.0f, 2, 6, 10, 2)
        add("PPL", "2", "Tag 2 – Pull", "Kelso Shrugs (Rudermaschine)", "Oberer Rücken", "lbs", 5.0f, 2, 8, 12, 3)
        add("PPL", "2", "Tag 2 – Pull", "Reverse Butterfly Maschine", "Hintere Schulter", "lbs", 5.0f, 2, 8, 12, 4)
        add("PPL", "2", "Tag 2 – Pull", "Recline / Sigma Curl Kurzhantel", "Bizeps", "kg", 1.0f, 2, 7, 10, 5)
        add("PPL", "2", "Tag 2 – Pull", "Hammer Curls Kurzhantel", "Bizeps", "kg", 1.0f, 2, 8, 11, 6)

        add("PPL", "3", "Tag 3 – Legs", "Rumänisches Kreuzheben Langhantel (RDL)", "Hamstrings", "kg", 2.5f, 2, 6, 9, 1)
        add("PPL", "3", "Tag 3 – Legs", "Bulgarian Split Squat Kurzhantel", "Quads", "kg", 2.0f, 2, 6, 9, 2)
        add("PPL", "3", "Tag 3 – Legs", "Beinpresse sitzend", "Quads", "lbs", 10.0f, 2, 8, 10, 3)
        add("PPL", "3", "Tag 3 – Legs", "Beinbeugen sitzend Maschine", "Hamstrings", "lbs", 5.0f, 2, 8, 12, 4)
        add("PPL", "3", "Tag 3 – Legs", "Hüftadduktion Maschine", "Adduktoren", "lbs", 5.0f, 2, 8, 12, 5)
        add("PPL", "3", "Tag 3 – Legs", "Hüftabduktion Maschine", "Abduktoren", "lbs", 5.0f, 2, 8, 12, 6)
        add("PPL", "3", "Tag 3 – Legs", "Wadenheben stehend Kurzhantel", "Waden", "kg", 2.0f, 2, 8, 12, 7)

        // 3. PUSH / PULL / GANZKÖRPER
        add("PP_GK", "1", "Tag 1 – Push", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 1)
        add("PP_GK", "1", "Tag 1 – Push", "Cable Flys (Mitte)", "Brust", "lbs", 2.5f, 2, 8, 12, 2)
        add("PP_GK", "1", "Tag 1 – Push", "Schulterdrücken sitzend Kurzhantel", "Vordere Schulter", "kg", 2.0f, 2, 6, 9, 3)
        add("PP_GK", "1", "Tag 1 – Push", "Seitheben sitzend Kurzhantel", "Seitliche Schulter", "kg", 1.0f, 2, 8, 12, 4)
        add("PP_GK", "1", "Tag 1 – Push", "Trizepsdrücken Maschine", "Trizeps", "lbs", 5.0f, 2, 8, 11, 5)
        add("PP_GK", "1", "Tag 1 – Push", "Overhead Trizeps Extensions Kabel", "Trizeps", "lbs", 2.5f, 2, 8, 12, 6)

        add("PP_GK", "2", "Tag 2 – Pull", "Latzug Enger Griff Kabelzug", "Latissimus", "lbs", 5.0f, 2, 6, 9, 1)
        add("PP_GK", "2", "Tag 2 – Pull", "Sitzendes Rudern V-Griff Kabelzug", "Oberer Rücken", "lbs", 5.0f, 2, 6, 10, 2)
        add("PP_GK", "2", "Tag 2 – Pull", "Kelso Shrugs (Rudermaschine)", "Oberer Rücken", "lbs", 5.0f, 2, 8, 12, 3)
        add("PP_GK", "2", "Tag 2 – Pull", "Reverse Butterfly Maschine", "Hintere Schulter", "lbs", 5.0f, 2, 8, 12, 4)
        add("PP_GK", "2", "Tag 2 – Pull", "African Curl", "Bizeps", "kg", 1.0f, 2, 7, 10, 5)
        add("PP_GK", "2", "Tag 2 – Pull", "Recline / Sigma Curl Kurzhantel", "Bizeps", "kg", 1.0f, 2, 8, 11, 6)

        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Rumänisches Kreuzheben Langhantel (RDL)", "Hamstrings", "kg", 2.5f, 2, 6, 9, 1)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Bulgarian Split Squat Kurzhantel", "Quads", "kg", 2.0f, 2, 6, 9, 2)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 3)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Klimmzüge (Pull-ups)", "Latissimus", "kg", 1.25f, 2, 6, 9, 4)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Hüftadduktion Maschine", "Adduktoren", "lbs", 5.0f, 2, 8, 12, 5)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Wadenheben stehend Kurzhantel", "Waden", "kg", 2.0f, 2, 8, 12, 6)

        // 4. GANZKÖRPER 3X
        add("GK_3X", "1", "Tag 1 – GK A", "Sumo-Kniebeuge Langhantel", "Quads", "kg", 2.5f, 2, 6, 9, 1)
        add("GK_3X", "1", "Tag 1 – GK A", "Latzug Enger Griff Kabelzug", "Latissimus", "lbs", 5.0f, 2, 6, 9, 2)
        add("GK_3X", "1", "Tag 1 – GK A", "Schulterdrücken sitzend Kurzhantel", "Vordere Schulter", "kg", 2.0f, 2, 6, 9, 3)
        add("GK_3X", "1", "Tag 1 – GK A", "Kelso Shrugs (Rudermaschine)", "Oberer Rücken", "lbs", 5.0f, 2, 8, 12, 4)
        add("GK_3X", "1", "Tag 1 – GK A", "Trizeps-Dips", "Trizeps", "kg", 2.5f, 2, 6, 10, 5)
        add("GK_3X", "1", "Tag 1 – GK A", "African Curl", "Bizeps", "kg", 1.0f, 2, 7, 10, 6)
        add("GK_3X", "1", "Tag 1 – GK A", "Wadenheben stehend Kurzhantel", "Waden", "kg", 2.0f, 2, 8, 12, 7)

        add("GK_3X", "2", "Tag 2 – GK B", "Rumänisches Kreuzheben Langhantel (RDL)", "Hamstrings", "kg", 2.5f, 2, 6, 9, 1)
        add("GK_3X", "2", "Tag 2 – GK B", "Bulgarian Split Squat Kurzhantel", "Quads", "kg", 2.0f, 2, 6, 9, 2)
        add("GK_3X", "2", "Tag 2 – GK B", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 3)
        add("GK_3X", "2", "Tag 2 – GK B", "Sitzendes Rudern V-Griff Kabelzug", "Oberer Rücken", "lbs", 5.0f, 2, 6, 10, 4)
        add("GK_3X", "2", "Tag 2 – GK B", "Einarmiges Seitheben Kabelzug", "Seitliche Schulter", "lbs", 2.5f, 2, 8, 12, 5)
        add("GK_3X", "2", "Tag 2 – GK B", "Reverse Butterfly Maschine", "Hintere Schulter", "lbs", 5.0f, 2, 8, 12, 6)
        add("GK_3X", "2", "Tag 2 – GK B", "Hüftadduktion Maschine", "Adduktoren", "lbs", 5.0f, 2, 8, 12, 7)

        add("GK_3X", "3", "Tag 3 – GK C", "Einbeinige Beinpresse Maschine", "Quads", "lbs", 5.0f, 2, 8, 10, 1)
        add("GK_3X", "3", "Tag 3 – GK C", "Beinbeugen sitzend Maschine", "Hamstrings", "lbs", 5.0f, 2, 8, 12, 2)
        add("GK_3X", "3", "Tag 3 – GK C", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 3)
        add("GK_3X", "3", "Tag 3 – GK C", "Klimmzüge (Pull-ups)", "Latissimus", "kg", 1.25f, 2, 6, 9, 4)
        add("GK_3X", "3", "Tag 3 – GK C", "Seitheben sitzend Kurzhantel", "Seitliche Schulter", "kg", 1.0f, 2, 8, 12, 5)
        add("GK_3X", "3", "Tag 3 – GK C", "Recline / Sigma Curl Kurzhantel", "Bizeps", "kg", 1.0f, 2, 7, 10, 6)
        add("GK_3X", "3", "Tag 3 – GK C", "Trizepsdrücken Kurzhantel", "Trizeps", "kg", 1.0f, 2, 8, 12, 7)

        return list
    }

    fun defaultRecipes(): List<RecipeEntity> = listOf(
        RecipeEntity(
            title = "Beef & Burger Slop Bowl (5 Zutaten)",
            category = "Meal Prep",
            prepMinutes = 25,
            calories = 695,
            protein = 62f,
            carbs = 54f,
            fat = 24f,
            ingredientsText = listOf(
                "220 g mageres Rinderfaschiertes (7% Fett)",
                "220 g Süßkartoffelwürfel",
                "80 g Eisbergsalat & Essiggurkerl",
                "35 g Feta light",
                "100 g Skyr + 1 TL Senf + Paprikapulver + 10 g Kürbiskerne"
            ).joinToString("\n"),
            stepsText = listOf(
                "Süßkartoffelwürfel mit Salz & Paprika bei 200 °C Umluft 20 Min. knusprig backen.",
                "Faschiertes krümelig anbraten und kräftig würzen.",
                "Skyr mit Senf, Gurkerlwasser & Gewürzen zur Big-Mac-Sauce verrühren.",
                "In einer Bowl schichten und mit Feta & Kürbiskernen toppen."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "High-Protein Shakshuka mit Feta & Skyr",
            category = "Frühstück",
            prepMinutes = 18,
            calories = 540,
            protein = 44f,
            carbs = 32f,
            fat = 24f,
            ingredientsText = listOf(
                "3 Eier (Größe L) + 100 ml Eiklar",
                "250 g gehackte Tomaten (Dose)",
                "1 rote Paprika & 1 kleine Zwiebel",
                "40 g Feta light & 80 g Skyr"
            ).joinToString("\n"),
            stepsText = listOf(
                "Zwiebel und Paprika kurz anschwitzen.",
                "Tomaten und Gewürze zugeben, 6 Min. einköcheln.",
                "Mulden formen, Eier + Eiklar hineingeben, mit Deckel 6 Min. stocken lassen.",
                "Mit Feta und Skyr toppen."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Thermomix Creamy Chicken & Basmati Bowl",
            category = "Meal Prep",
            prepMinutes = 22,
            calories = 660,
            protein = 64f,
            carbs = 72f,
            fat = 11f,
            ingredientsText = listOf(
                "230 g Hühnerbrustfilet",
                "90 g Basmatireis (trocken)",
                "120 g Brokkoliröschen",
                "80 g Frischkäse light (0,2%–5%)"
            ).joinToString("\n"),
            stepsText = listOf(
                "Reis im Gareinsatz und Brokkoli im Varoma 18 Min. garen.",
                "Hühnerbrust anbraten, mit Brühe & Frischkäse cremig einkochen.",
                "Zusammen anrichten."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Post-Workout Protein Rice Pudding",
            category = "Pre/Post-Workout",
            prepMinutes = 8,
            calories = 510,
            protein = 46f,
            carbs = 68f,
            fat = 5f,
            ingredientsText = listOf(
                "75 g Instant-Reispudding",
                "40 g Whey Isolat (Vanille oder Zimt)",
                "150 g Skyr natur",
                "100 g Beeren & Zimt"
            ).joinToString("\n"),
            stepsText = listOf(
                "Reispudding mit 300 ml kochendem Wasser anrühren und 2 Min. quellen lassen.",
                "Whey Isolat und Skyr glatt unterrühren, mit Beeren toppen."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Puten-Süßkartoffel-Pfanne mit Spiegelei",
            category = "Quick",
            prepMinutes = 15,
            calories = 620,
            protein = 58f,
            carbs = 52f,
            fat = 18f,
            ingredientsText = listOf(
                "200 g Putenschnitzel",
                "200 g Süßkartoffelwürfel",
                "2 Spiegeleier",
                "1 Handvoll Babyspinat & Cocktailtomaten"
            ).joinToString("\n"),
            stepsText = listOf(
                "Putenstreifen und Süßkartoffelwürfel goldbraun braten.",
                "Spinat und Tomaten kurz mitschwenken, mit 2 Spiegeleiern servieren."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Overnight Skyr Cheesecake Bowl",
            category = "Frühstück",
            prepMinutes = 5,
            calories = 460,
            protein = 52f,
            carbs = 44f,
            fat = 7f,
            ingredientsText = listOf(
                "300 g Skyr natur",
                "25 g Whey Isolat",
                "40 g Haferflocken",
                "80 g Himbeeren"
            ).joinToString("\n"),
            stepsText = listOf(
                "Skyr, Whey und Haferflocken glatt rühren.",
                "Über Nacht kalt stellen und mit Himbeeren toppen."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "High-Protein Hähnchen-Wraps (Chefkoch-Klassiker)",
            category = "Quick",
            prepMinutes = 15,
            calories = 590,
            protein = 54f,
            carbs = 56f,
            fat = 15f,
            ingredientsText = listOf(
                "2 Protein-Tortilla-Wraps",
                "200 g Hühnerbruststreifen",
                "100 g Skyr + Knoblauch & Kräuter",
                "60 g Eisbergsalat, Paprika & Tomate",
                "25 g Reibekäse light"
            ).joinToString("\n"),
            stepsText = listOf(
                "Hähnchenstreifen mit Paprikapulver, Salz & Pfeffer scharf anbraten.",
                "Wraps mit Knoblauch-Skyr bestreichen, mit Fleisch, Gemüse & Käse füllen.",
                "Fest einrollen und kurz in der Pfanne oder im Kontaktgrill knusprig toasten."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Würzige Rindfleisch-Chili-Pfanne mit Reis",
            category = "Meal Prep",
            prepMinutes = 25,
            calories = 670,
            protein = 56f,
            carbs = 68f,
            fat = 18f,
            ingredientsText = listOf(
                "200 g mageres Rinderfaschiertes (5–7%)",
                "80 g Basmatireis (trocken)",
                "120 g Kidneybohnen & 60 g Mais",
                "200 g passierte Tomaten & 1 Paprika",
                "Kreuzkümmel, Chili, Knoblauch"
            ).joinToString("\n"),
            stepsText = listOf(
                "Reis nach Packungsanleitung kochen.",
                "Faschiertes mit gewürfelter Paprika scharf anbraten, passierte Tomaten, Bohnen & Mais dazugeben.",
                "10 Min. sämig einkochen, kräftig abschmecken und mit Reis servieren."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Knusprige Ofenkartoffeln mit Kräuter-Skyr & Huhn",
            category = "Meal Prep",
            prepMinutes = 30,
            calories = 610,
            protein = 60f,
            carbs = 62f,
            fat = 12f,
            ingredientsText = listOf(
                "300 g Kartoffelspalten",
                "220 g Hühnerbrustfilet",
                "150 g Skyr + Schnittlauch, Knoblauch & Zitrone",
                "1 TL Olivenöl, Rosmarin & Paprika"
            ).joinToString("\n"),
            stepsText = listOf(
                "Kartoffelspalten mit Öl & Gewürzen mischen und bei 210 °C 25 Min. knusprig backen.",
                "Hühnerbrust saftig anbraten und in Scheiben schneiden.",
                "Skyr mit Kräutern & etwas Wasser cremig rühren und dazu servieren."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Protein-Kaiserschmarrn mit Skyr & Beeren",
            category = "Frühstück",
            prepMinutes = 14,
            calories = 530,
            protein = 48f,
            carbs = 54f,
            fat = 12f,
            ingredientsText = listOf(
                "2 Eier + 100 ml Eiklar",
                "50 g Dinkelmehl oder Hafermehl",
                "30 g Whey Isolat Vanille",
                "100 g Skyr + 100 ml Milch 1,5%",
                "80 g Blaubeeren"
            ).joinToString("\n"),
            stepsText = listOf(
                "Alle Zutaten außer Beeren zu einem glatten Teig verrühren.",
                "In beschichteter Pfanne bei mittlerer Hitze ausbacken, wenden und in Stücke zupfen.",
                "Mit Beeren und etwas Zimt genießen."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Hähnchen-Curry mit Basmati & Brokkoli",
            category = "Meal Prep",
            prepMinutes = 22,
            calories = 640,
            protein = 58f,
            carbs = 66f,
            fat = 14f,
            ingredientsText = listOf(
                "220 g Hühnerbrust gewürfelt",
                "80 g Basmatireis",
                "150 g Brokkoli & 1 Karotte",
                "100 ml Kokosmilch light + 1 EL Currypaste",
                "50 ml Gemüsebrühe"
            ).joinToString("\n"),
            stepsText = listOf(
                "Reis kochen. Huhn in der Pfanne goldbraun anbraten.",
                "Currypaste kurz mitrösten, Gemüse, Brühe und Kokosmilch light angießen.",
                "8–10 Min. köcheln lassen und über dem Reis anrichten."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "High-Protein Pasta Bolognese (Mager)",
            category = "Meal Prep",
            prepMinutes = 20,
            calories = 680,
            protein = 56f,
            carbs = 76f,
            fat = 15f,
            ingredientsText = listOf(
                "90 g Vollkorn- oder High-Protein-Pasta",
                "180 g mageres Rinderfaschiertes (5–7%)",
                "250 g passierte Tomaten + 1 Zwiebel & Knoblauch",
                "15 g Parmesan gerieben",
                "Oregano & Basilikum"
            ).joinToString("\n"),
            stepsText = listOf(
                "Pasta al dente kochen.",
                "Zwiebel & Faschiertes scharf anbraten, passierte Tomaten und Kräuter zugeben und 10 Min. einkochen.",
                "Mit Pasta mischen und Parmesan darüberstreuen."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Griechische Gyros-Reis-Bowl mit Tzatziki-Skyr",
            category = "Meal Prep",
            prepMinutes = 20,
            calories = 630,
            protein = 58f,
            carbs = 60f,
            fat = 16f,
            ingredientsText = listOf(
                "220 g Hähnchen- oder Putengeschnetzeltes + Gyrosgewürz",
                "75 g Reis (trocken)",
                "120 g Skyr + Gurke geraspelt + Knoblauch",
                "30 g Feta light & Kirschtomaten"
            ).joinToString("\n"),
            stepsText = listOf(
                "Reis kochen und Fleisch mit Gyrosgewürz knusprig braten.",
                "Skyr mit ausgedrückter Gurke & Knoblauch zu Tzatziki verrühren.",
                "Alles in einer Bowl anrichten und mit Feta toppen."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Pre-Workout Banana-Oat-Whey Shake",
            category = "Pre/Post-Workout",
            prepMinutes = 3,
            calories = 420,
            protein = 38f,
            carbs = 56f,
            fat = 5f,
            ingredientsText = listOf(
                "1 reife Banane (120 g)",
                "40 g zarte Haferflocken",
                "35 g Whey Isolat",
                "300 ml Wasser oder fettarme Milch",
                "1 Prise Salz (Pump)"
            ).joinToString("\n"),
            stepsText = listOf(
                "Alle Zutaten in den Mixer oder Thermomix geben.",
                "30 Sekunden cremig mixen und 45–60 Min. vor dem Training trinken."
            ).joinToString("\n")
        ),
        RecipeEntity(
            title = "Kürbis-Süßkartoffel-Blech mit Feta & Hähnchen",
            category = "Meal Prep",
            prepMinutes = 30,
            calories = 595,
            protein = 57f,
            carbs = 50f,
            fat = 17f,
            ingredientsText = listOf(
                "200 g Hokkaido-Kürbis in Spalten",
                "150 g Süßkartoffelwürfel",
                "210 g Hähnchenbrust",
                "40 g Feta light",
                "100 g Knoblauch-Skyr-Dip"
            ).joinToString("\n"),
            stepsText = listOf(
                "Kürbis und Süßkartoffel gewürzt bei 200 °C 25 Min. im Ofen rösten.",
                "Hähnchen anbraten oder die letzten 15 Min. mit aufs Blech legen.",
                "Mit zerbröseltem Feta und Skyr-Dip servieren."
            ).joinToString("\n")
        )
    )

    fun defaultSavedFoods(): List<SavedFoodEntity> = listOf(
        SavedFoodEntity(name = "Skyr Natur (0,2% Fett)", brand = "Milbona / Spar", kcalPer100g = 62f, proteinPer100g = 11.0f, carbsPer100g = 4.0f, fatPer100g = 0.2f, defaultPortionGrams = 250f, isPinned = true),
        SavedFoodEntity(name = "Rühl24 Whey Isolat 90", brand = "Rühl24", kcalPer100g = 368f, proteinPer100g = 88.0f, carbsPer100g = 1.5f, fatPer100g = 1.0f, defaultPortionGrams = 35f, isPinned = true),
        SavedFoodEntity(name = "Rinderfaschiertes mager (7% Fett)", brand = "Metzger / Supermarkt", kcalPer100g = 152f, proteinPer100g = 21.0f, carbsPer100g = 0f, fatPer100g = 7.0f, defaultPortionGrams = 220f, isPinned = false),
        SavedFoodEntity(name = "Süßkartoffel (roh)", brand = "Frisch", kcalPer100g = 86f, proteinPer100g = 1.6f, carbsPer100g = 20.1f, fatPer100g = 0.1f, defaultPortionGrams = 220f, isPinned = false),
        SavedFoodEntity(name = "Feta Light (9% Fett)", brand = "Salakis", kcalPer100g = 165f, proteinPer100g = 19.0f, carbsPer100g = 0.8f, fatPer100g = 9.0f, defaultPortionGrams = 40f, isPinned = false),
        SavedFoodEntity(name = "Hühnerbrustfilet (roh)", brand = "Frisch", kcalPer100g = 110f, proteinPer100g = 23.0f, carbsPer100g = 0f, fatPer100g = 1.5f, defaultPortionGrams = 220f, isPinned = true),
        SavedFoodEntity(name = "Haferflocken zart", brand = "Standard", kcalPer100g = 372f, proteinPer100g = 13.5f, carbsPer100g = 58.7f, fatPer100g = 7.0f, defaultPortionGrams = 60f, isPinned = false),
        SavedFoodEntity(name = "Reispudding Instant", brand = "Rühl24 / ESN", kcalPer100g = 355f, proteinPer100g = 7.5f, carbsPer100g = 78.0f, fatPer100g = 0.8f, defaultPortionGrams = 75f, isPinned = false)
    )

    fun defaultComboMeals(): List<ComboMealEntity> = listOf(
        ComboMealEntity(
            name = "Beef & Burger Slop Bowl",
            ingredientsSummary = "220g Rind 7%, 220g Süßkartoffel, 100g Skyr-Sauce, 35g Feta, Salat & Kürbiskerne",
            totalGrams = 665f,
            calories = 695,
            protein = 62f,
            carbs = 54f,
            fat = 24f
        ),
        ComboMealEntity(
            name = "Post-Workout Rice Pudding + Whey",
            ingredientsSummary = "75g Rice Pudding, 40g Whey Isolat, 150g Skyr, 100g Beeren",
            totalGrams = 365f,
            calories = 510,
            protein = 46f,
            carbs = 68f,
            fat = 5f
        )
    )

    fun defaultSupplements(): List<SupplementItemEntity> = listOf(
        SupplementItemEntity(name = "Vitamin D3 + K2", dosage = "Morgens zur Mahlzeit"),
        SupplementItemEntity(name = "Kreatin Monohydrat", dosage = "5 g täglich"),
        SupplementItemEntity(name = "Pre-Workout / Elektrolyte", dosage = "Vor dem Training")
    )
}
