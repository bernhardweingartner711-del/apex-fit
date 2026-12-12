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
        "Trizeps",
        "Unterarm & Griffkraft",
        "Bauch"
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
        "Bizeps", "Unterarm & Griffkraft" -> "CURL"
        "Trizeps" -> "TRICEPS"
        else -> "PRESS"
    }

    private fun visualTypeForExercise(name: String, muscleGroup: String): String {
        val n = name.lowercase()
        return when {
            n.contains("fly") || n.contains("butterfly") || n.contains("pec deck") -> "FLY"
            n.contains("schräg") || n.contains("incline") -> "INCLINE_PRESS"
            n.contains("flachbank") || n.contains("brustpresse") || n.contains("bankdrücken") -> "FLAT_PRESS"
            n.contains("schulterdrücken") || n.contains("overhead press") || n.contains("schulterpresse") || n.contains("arnold") || n.contains("frontheben") -> "SHOULDER_PRESS"
            n.contains("klimmzüge") || n.contains("latzug") || n.contains("pullover") || n.contains("überzüge") -> "PULL_VERT"
            n.contains("kelso") || n.contains("shrug") -> "SHRUG"
            n.contains("rudern") || n.contains("row") -> "ROW"
            n.contains("reverse") || n.contains("face pull") || n.contains("rear delt") || n.contains("vorgebeugtes seitheben") -> "REAR_DELT"
            n.contains("seitheben") || n.contains("lateral") -> "LATERAL"
            n.contains("bulgarian") || n.contains("split squat") || n.contains("ausfallschritt") || n.contains("lunge") -> "LUNGE"
            n.contains("beinstrecker") || n.contains("leg extension") || n.contains("sissy") -> "LEG_EXT"
            n.contains("beinpresse") || n.contains("hack squat") || n.contains("kniebeuge") || n.contains("squat") -> "SQUAT"
            n.contains("beinbeugen") || n.contains("leg curl") || n.contains("nordic") -> "LEG_CURL"
            n.contains("rumänisches") || n.contains("rdl") || n.contains("kreuzheben") || n.contains("good morning") -> "HINGE"
            n.contains("hip thrust") || n.contains("glute") || n.contains("hyperextension") || n.contains("kickback") -> "GLUTE_BRIDGE"
            n.contains("adduktion") || n.contains("abduktion") || n.contains("copenhagen") -> "HIP"
            n.contains("waden") -> "CALF"
            n.contains("hammer") -> "HAMMER_CURL"
            n.contains("preacher") || n.contains("scott") -> "PREACHER_CURL"
            n.contains("unterarm") || n.contains("wrist") || n.contains("griffkraft") || n.contains("dead hang") || n.contains("farmer") -> "FOREARM"
            n.contains("curl") -> "CURL"
            n.contains("overhead") || n.contains("french") || n.contains("skull") -> "OVERHEAD_TRI"
            n.contains("dip") -> "DIP"
            n.contains("trizeps") || n.contains("pushdown") -> "TRICEPS"
            else -> visualTypeForMuscle(muscleGroup)
        }
    }

    fun defaultInstructionsFor(name: String, muscleGroup: String): String {
        return when {
            name.contains("Unterarm", true) || name.contains("Griffkraft", true) || name.contains("Wrist", true) || name.contains("Dead Hang", true) || name.contains("Farmer", true) ->
                "1. Unterarme stabil ablegen oder Gewicht fest greifen ohne den Rumpf zu verdrehen.\n2. Bewegung kontrolliert über den vollen Gelenk- oder Griffweg ausführen.\n3. Am Endpunkt kurz spannen und langsam in die Dehnung zurücklassen."
            name.contains("Schrägbank", true) || name.contains("Incline", true) ->
                "1. Bank auf ca. 30° einstellen, Schulterblätter nach hinten-unten fixieren.\n2. Gewicht kontrolliert zur oberen Brust absenken, Ellenbogen leicht angewinkelt.\n3. Kraftvoll nach oben drücken, ohne die Schultern nach vorne zu schieben."
            name.contains("Flachbank", true) || name.contains("Brustpresse", true) || name.contains("Fly", true) || name.contains("Butterfly", true) ->
                "1. Schulterblätter stabil auf der Lehne fixieren, Brust leicht aufrichten.\n2. Kontrolliert in die Dehnung führen, ohne das Schultergelenk zu überlasten.\n3. Aus der Brust sauber zusammendrücken und kurz spannen."
            name.contains("Klimmzüge", true) || name.contains("Latzug", true) || name.contains("Überzüge", true) || name.contains("Pullover", true) ->
                "1. Schultern vor dem Zug aktiv nach unten ziehen und den Rumpf stabil halten.\n2. Zugbewegung aus dem Latissimus führen, nicht mit Schwung reißen.\n3. Kontrolliert zurück in die volle Dehnung des seitlichen Rückens."
            name.contains("Rudern", true) || name.contains("Row", true) || name.contains("Kelso", true) ->
                "1. Oberkörper stabil halten, keinen Schwung aus dem unteren Rücken holen.\n2. Ellenbogen bzw. Schulterblätter gezielt nach hinten führen.\n3. Kontrolliert zurück in die Dehnung des oberen Rückens."
            name.contains("Seitheben", true) || name.contains("Lateral", true) || name.contains("Reverse", true) || name.contains("Face Pull", true) ->
                "1. Schultern entspannt tief halten, nicht zu den Ohren ziehen.\n2. Arme kontrolliert seitlich oder nach hinten-außen führen.\n3. Langsam gegen den Widerstand absenken."
            name.contains("Schulterdrücken", true) || name.contains("Overhead Press", true) || name.contains("Schulterpresse", true) ->
                "1. Rumpf fest anspannen, Hantel oder Griffe kontrolliert bis Kinn-/Ohrhöhe führen.\n2. Senkrecht nach oben drücken, ohne ins Hohlkreuz zu fallen.\n3. Sauber und kontrolliert ablassen."
            name.contains("Bulgarian", true) || name.contains("Beinpresse", true) || name.contains("Hack Squat", true) || name.contains("Kniebeuge", true) || name.contains("Beinstrecker", true) ->
                "1. Füße bzw. Polster stabil ausrichten, Rumpf unter Spannung halten.\n2. Tief und kontrolliert absenken, Knie sauber in Richtung Fußspitzen führen.\n3. Kraftvoll hochdrücken, ohne oben hart durchzuschlagen."
            name.contains("Rumänisches", true) || name.contains("RDL", true) || name.contains("Beinbeugen", true) || name.contains("Hip Thrust", true) || name.contains("Hyperextension", true) ->
                "1. Hüfte bzw. Knieachse sauber führen, Rücken neutral stabil halten.\n2. Kontrolliert in die Dehnung gehen und am Endpunkt kurz spannen.\n3. Kraftvoll über die hintere Kette / Hüfte zurück in die Ausgangsposition."
            name.contains("Adduktion", true) || name.contains("Abduktion", true) || name.contains("Copenhagen", true) ->
                "1. Aufrecht und stabil sitzen oder stützen, Bewegung rein aus der Hüfte.\n2. Kontrolliert in den vollen Bewegungsradius gehen.\n3. Ohne Abfedern zurückführen."
            name.contains("Waden", true) ->
                "1. Unten in der vollen Dehnung 1 Sek. pausieren, um den Feder-Effekt zu vermeiden.\n2. Kraftvoll auf die Fußballen drücken und oben kurz spannen.\n3. Langsam und kontrolliert absenken."
            name.contains("Curl", true) ->
                "1. Oberarme stabil halten, keinen Schwung aus der Schulter holen.\n2. Kontrolliert hochcurlen und am Endpunkt kurz anspannen.\n3. Langsam in die Streckung ablassen."
            name.contains("Trizeps", true) || name.contains("Dips", true) ->
                "1. Ellenbogen stabil positionieren und sauber durchstrecken.\n2. Trizeps am Ende kurz spannen.\n3. Kontrolliert zurück in die Beugung."
            else ->
                "1. Stabile Position einnehmen und $muscleGroup gezielt anspannen.\n2. Gewicht kontrolliert bewegen.\n3. Sauber ohne Schwung trainieren."
        }
    }

    fun defaultExerciseCatalog(): List<ExerciseCatalogEntity> {
        val rawList = listOf(
            // 1. Obere Brust (10 Übungen)
            ExerciseCatalogEntity(name = "Schrägbankdrücken Kurzhantel", muscleGroup = "Obere Brust", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f, setupNote = "Bank auf 30° einstellen"),
            ExerciseCatalogEntity(name = "Schrägbankdrücken Langhantel", muscleGroup = "Obere Brust", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Schrägbankdrücken Multipresse", muscleGroup = "Obere Brust", equipment = "Multipresse", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Incline Chest Press Maschine", muscleGroup = "Obere Brust", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Low-to-High Cable Flys", muscleGroup = "Obere Brust", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Schrägbank-Fly Kurzhantel", muscleGroup = "Obere Brust", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Incline Hammer Strength Press", muscleGroup = "Obere Brust", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Schrägbankdrücken Kabelzug", muscleGroup = "Obere Brust", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Einarmiges Schrägbankdrücken KH", muscleGroup = "Obere Brust", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Landmine Chest Press (Schräg)", muscleGroup = "Obere Brust", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),

            // 2. Brust (10 Übungen)
            ExerciseCatalogEntity(name = "Flachbankdrücken Langhantel", muscleGroup = "Brust", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Flachbankdrücken Kurzhantel", muscleGroup = "Brust", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Brustpresse Maschine", muscleGroup = "Brust", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Cable Flys (Mitte)", muscleGroup = "Brust", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Butterfly / Pec Deck", muscleGroup = "Brust", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Flachbank-Fly Kurzhantel", muscleGroup = "Brust", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Liegestütze (Gewichtet / Defizit)", muscleGroup = "Brust", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Brust-Dips vorgebeugt", muscleGroup = "Brust", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "High-to-Low Cable Flys", muscleGroup = "Brust", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Flat Machine Press (Plate Loaded)", muscleGroup = "Brust", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),

            // 3. Latissimus (10 Übungen)
            ExerciseCatalogEntity(name = "Klimmzüge (Pull-ups)", muscleGroup = "Latissimus", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.25f),
            ExerciseCatalogEntity(name = "Latzug Enger Griff Kabelzug", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Latzug Breiter Griff Kabelzug", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Einarmiger Latzug Kabelzug", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Überzüge Kabelzug (Pullovers)", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Überzüge Kurzhantel (Pullover)", muscleGroup = "Latissimus", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Lat Pulldown Maschine", muscleGroup = "Latissimus", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Neutralgriff Klimmzüge (Chin-ups)", muscleGroup = "Latissimus", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.25f),
            ExerciseCatalogEntity(name = "Einarmiges Rudern Kabelzug (Lat)", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Straight-Arm Rope Pulldown", muscleGroup = "Latissimus", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

            // 4. Oberer Rücken (10 Übungen)
            ExerciseCatalogEntity(name = "Sitzendes Rudern V-Griff Kabelzug", muscleGroup = "Oberer Rücken", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Kelso Shrugs (Rudermaschine)", muscleGroup = "Oberer Rücken", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Chest-Supported T-Bar Row", muscleGroup = "Oberer Rücken", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Langhantelrudern vorgebeugt", muscleGroup = "Oberer Rücken", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Einarmiges Kurzhantelrudern", muscleGroup = "Oberer Rücken", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "High Row Maschine", muscleGroup = "Oberer Rücken", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Breites Rudern Kabelzug", muscleGroup = "Oberer Rücken", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Schrägbank-Kurzhantelrudern", muscleGroup = "Oberer Rücken", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "T-Bar Rudern frei", muscleGroup = "Oberer Rücken", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Shrugs Kurzhantel / Langhantel", muscleGroup = "Oberer Rücken", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),

            // 5. Hintere Schulter (10 Übungen)
            ExerciseCatalogEntity(name = "Reverse Butterfly Maschine", muscleGroup = "Hintere Schulter", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Face Pulls Kabelzug", muscleGroup = "Hintere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Vorgebeugtes Seitheben Kurzhantel", muscleGroup = "Hintere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Rear Delt Cable Pulls", muscleGroup = "Hintere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Schrägbank-Reverse-Fly Kurzhantel", muscleGroup = "Hintere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Einarmige Reverse Cable Flys", muscleGroup = "Hintere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Reverse Pec Deck einarmig", muscleGroup = "Hintere Schulter", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Lying Rear Delt Raises", muscleGroup = "Hintere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "High-Cable Rear Delt Row", muscleGroup = "Hintere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Band / Cable Pull-Aparts", muscleGroup = "Hintere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

            // 6. Seitliche Schulter (10 Übungen)
            ExerciseCatalogEntity(name = "Einarmiges Seitheben Kabelzug", muscleGroup = "Seitliche Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Seitheben sitzend Kurzhantel", muscleGroup = "Seitliche Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Seitheben Maschine", muscleGroup = "Seitliche Schulter", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Egyptian Cable Lateral Raise", muscleGroup = "Seitliche Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Seitheben stehend Kurzhantel", muscleGroup = "Seitliche Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Beidarmiges Seitheben Kabelzug", muscleGroup = "Seitliche Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Schrägbank-Seitheben (Lean-In)", muscleGroup = "Seitliche Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Cuffed Cable Lateral Raise", muscleGroup = "Seitliche Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Lateral Raise Maschine (Plate)", muscleGroup = "Seitliche Schulter", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Partial Cable Lateral Raises", muscleGroup = "Seitliche Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

            // 7. Vordere Schulter (10 Übungen)
            ExerciseCatalogEntity(name = "Schulterdrücken sitzend Kurzhantel", muscleGroup = "Vordere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Overhead Press Langhantel", muscleGroup = "Vordere Schulter", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Schulterpresse Maschine", muscleGroup = "Vordere Schulter", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Schulterdrücken Multipresse", muscleGroup = "Vordere Schulter", equipment = "Multipresse", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Arnold Press Kurzhantel", muscleGroup = "Vordere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Frontheben Kabelzug", muscleGroup = "Vordere Schulter", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Frontheben Kurzhantel", muscleGroup = "Vordere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Landmine Press", muscleGroup = "Vordere Schulter", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Stehendes Kurzhantel-Drücken", muscleGroup = "Vordere Schulter", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Seated Shoulder Press (Plate)", muscleGroup = "Vordere Schulter", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),

            // 8. Quads (10 Übungen)
            ExerciseCatalogEntity(name = "Bulgarian Split Squat Kurzhantel", muscleGroup = "Quads", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Beinpresse sitzend", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),
            ExerciseCatalogEntity(name = "Einbeinige Beinpresse Maschine", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Sumo-Kniebeuge Langhantel", muscleGroup = "Quads", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Hack Squat Maschine", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Beinstrecker Maschine (Leg Extension)", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Kniebeuge Langhantel (High Bar)", muscleGroup = "Quads", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Pendulum Squat Maschine", muscleGroup = "Quads", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Sissy Squat / Quad-Lean", muscleGroup = "Quads", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Ausfallschritte (Walking Lunges)", muscleGroup = "Quads", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),

            // 9. Hamstrings (10 Übungen)
            ExerciseCatalogEntity(name = "Rumänisches Kreuzheben Langhantel (RDL)", muscleGroup = "Hamstrings", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Rumänisches Kreuzheben Kurzhantel", muscleGroup = "Hamstrings", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Beinbeugen sitzend Maschine", muscleGroup = "Hamstrings", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Beinbeugen liegend Maschine", muscleGroup = "Hamstrings", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Einbeiniges Beinbeugen liegend", muscleGroup = "Hamstrings", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Einbeiniges Beinbeugen sitzend", muscleGroup = "Hamstrings", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Good Mornings Langhantel", muscleGroup = "Hamstrings", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Kreuzheben mit gestreckten Beinen", muscleGroup = "Hamstrings", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Nordic Hamstring Curl", muscleGroup = "Hamstrings", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Kabel-Beinbeugen stehend", muscleGroup = "Hamstrings", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

            // 10. Glutes / Unterer Rücken (10 Übungen)
            ExerciseCatalogEntity(name = "Hyperextension Gewichtet", muscleGroup = "Glutes / Unterer Rücken", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Hip Thrust Langhantel", muscleGroup = "Glutes / Unterer Rücken", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Glute Kickbacks Kabelzug", muscleGroup = "Glutes / Unterer Rücken", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Hip Thrust Maschine", muscleGroup = "Glutes / Unterer Rücken", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Glute Bridge Kurzhantel", muscleGroup = "Glutes / Unterer Rücken", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Back Extension Maschine", muscleGroup = "Glutes / Unterer Rücken", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Step-Ups hoch (Glute Fokus)", muscleGroup = "Glutes / Unterer Rücken", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Reverse Hyperextension", muscleGroup = "Glutes / Unterer Rücken", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Sumo RDL Kurzhantel", muscleGroup = "Glutes / Unterer Rücken", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "45° Glute Ham Raise", muscleGroup = "Glutes / Unterer Rücken", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),

            // 11. Adduktoren (10 Übungen)
            ExerciseCatalogEntity(name = "Hüftadduktion Maschine", muscleGroup = "Adduktoren", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Kabel-Adduktion stehend", muscleGroup = "Adduktoren", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Copenhagen Plank (Gewichtet)", muscleGroup = "Adduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Sumo-Squat Kurzhantel (Adduktoren)", muscleGroup = "Adduktoren", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Cossack Squat / Seitliche Kniebeuge", muscleGroup = "Adduktoren", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Einbeinige Adduktion Kabelzug", muscleGroup = "Adduktoren", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Adduktor-Maschine einbeinig", muscleGroup = "Adduktoren", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Side Lunge mit Glute/Adduktor-Fokus", muscleGroup = "Adduktoren", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Ball Squeeze / Isometrisch Adduktor", muscleGroup = "Adduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Beinpresse breit & tief", muscleGroup = "Adduktoren", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),

            // 12. Abduktoren (10 Übungen)
            ExerciseCatalogEntity(name = "Hüftabduktion Maschine", muscleGroup = "Abduktoren", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Kabel-Abduktion stehend", muscleGroup = "Abduktoren", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Seitliches Beinheben im Liegen", muscleGroup = "Abduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Clamshells mit Band", muscleGroup = "Abduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Monster Walk (Seitwärts)", muscleGroup = "Abduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Einbeinige Abduktion Kabelzug", muscleGroup = "Abduktoren", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Abduktor-Maschine vorgebeugt", muscleGroup = "Abduktoren", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Standing Hip Abduction (Cuff)", muscleGroup = "Abduktoren", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Side Plank mit Beinheben", muscleGroup = "Abduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Banded Glute Bridge (Knie nach außen)", muscleGroup = "Abduktoren", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),

            // 13. Waden (10 Übungen)
            ExerciseCatalogEntity(name = "Wadenheben stehend Kurzhantel", muscleGroup = "Waden", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Wadenheben stehend Maschine", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),
            ExerciseCatalogEntity(name = "Wadenheben sitzend Maschine", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Wadenheben in der Beinpresse", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),
            ExerciseCatalogEntity(name = "Einbeiniges Wadenheben stehend KH", muscleGroup = "Waden", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Wadenheben Hack Squat", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Wadenheben Multipresse", muscleGroup = "Waden", equipment = "Multipresse", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Donkey Calf Raise", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 10.0f),
            ExerciseCatalogEntity(name = "Einbeiniges Wadenheben sitzend", muscleGroup = "Waden", equipment = "Maschine", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Tibialis / Waden-Stretch-Hold", muscleGroup = "Waden", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 1.0f),

            // 14. Bizeps (10 Übungen)
            ExerciseCatalogEntity(name = "Recline / Sigma Curl Kurzhantel", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "African Curl", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Hammer Curls Kurzhantel", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Kabelcurls SZ-Stange", muscleGroup = "Bizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Preacher Curls Maschine", muscleGroup = "Bizeps", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "SZ-Langhantelcurls", muscleGroup = "Bizeps", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Einarmige Kabelcurls", muscleGroup = "Bizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Konzentrationscurls Kurzhantel", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Scott-Curls Kurzhantel", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Cross-Body Hammer Curls", muscleGroup = "Bizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),

            // 15. Trizeps (10 Übungen)
            ExerciseCatalogEntity(name = "Trizepsdrücken Kabel (Pushdowns)", muscleGroup = "Trizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Overhead Trizeps Extensions Kabel", muscleGroup = "Trizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Trizepsdrücken Kurzhantel", muscleGroup = "Trizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Trizepsdrücken Maschine", muscleGroup = "Trizeps", equipment = "Maschine", defaultUnit = "lbs", defaultWeightStep = 5.0f),
            ExerciseCatalogEntity(name = "Trizeps-Dips", muscleGroup = "Trizeps", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "French Press / Skullcrushers SZ", muscleGroup = "Trizeps", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Einarmige Trizeps-Pushdowns Kabel", muscleGroup = "Trizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Overhead Trizeps KH beidarmig", muscleGroup = "Trizeps", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Bankdrücken eng (Close Grip)", muscleGroup = "Trizeps", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Kickbacks Kabelzug", muscleGroup = "Trizeps", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),

            // 16. Unterarm & Griffkraft (10 Übungen)
            ExerciseCatalogEntity(name = "Unterarm-Curls (Handgelenkbeugen KH)", muscleGroup = "Unterarm & Griffkraft", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Reverse Unterarm-Curls (Handgelenkstrecken)", muscleGroup = "Unterarm & Griffkraft", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 1.0f),
            ExerciseCatalogEntity(name = "Kabel-Unterarmcurls", muscleGroup = "Unterarm & Griffkraft", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Griffkraft Dead Hang (Stange halten)", muscleGroup = "Unterarm & Griffkraft", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Reverse Curls SZ / Kabel", muscleGroup = "Unterarm & Griffkraft", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Langhantel-Unterarmcurls sitzend", muscleGroup = "Unterarm & Griffkraft", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Reverse Langhantel-Curls", muscleGroup = "Unterarm & Griffkraft", equipment = "Langhantel", defaultUnit = "kg", defaultWeightStep = 2.0f),
            ExerciseCatalogEntity(name = "Farmer's Walk / Griffkraft-Gehen", muscleGroup = "Unterarm & Griffkraft", equipment = "Kurzhantel", defaultUnit = "kg", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Kabel-Reverse-Unterarmcurls", muscleGroup = "Unterarm & Griffkraft", equipment = "Kabelzug", defaultUnit = "lbs", defaultWeightStep = 2.5f),
            ExerciseCatalogEntity(name = "Einarmiger Dead Hang / Griff-Hold", muscleGroup = "Unterarm & Griffkraft", equipment = "Körpergewicht", defaultUnit = "kg", defaultWeightStep = 2.0f)
        )

        return rawList.map {
            it.copy(
                instructions = defaultInstructionsFor(it.name, it.muscleGroup),
                visualType = visualTypeForExercise(it.name, it.muscleGroup)
            )
        }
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

        add("UL_GK", "1", "Tag 1 – Upper", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 1)
        add("UL_GK", "1", "Tag 1 – Upper", "Latzug Enger Griff Kabelzug", "Latissimus", "lbs", 5.0f, 2, 6, 9, 2)
        add("UL_GK", "1", "Tag 1 – Upper", "Sitzendes Rudern V-Griff Kabelzug", "Oberer Rücken", "lbs", 5.0f, 2, 6, 10, 3)
        add("UL_GK", "1", "Tag 1 – Upper", "Schulterdrücken sitzend Kurzhantel", "Vordere Schulter", "kg", 2.0f, 2, 6, 9, 4)
        add("UL_GK", "1", "Tag 1 – Upper", "Reverse Butterfly Maschine", "Hintere Schulter", "lbs", 5.0f, 2, 8, 12, 5)
        add("UL_GK", "1", "Tag 1 – Upper", "Recline / Sigma Curl Kurzhantel", "Bizeps", "kg", 1.0f, 2, 7, 10, 6)
        add("UL_GK", "1", "Tag 1 – Upper", "Trizepsdrücken Kabel (Pushdowns)", "Trizeps", "lbs", 2.5f, 2, 8, 12, 7)
        add("UL_GK", "1", "Tag 1 – Upper", "Unterarm-Curls (Handgelenkbeugen KH)", "Unterarm & Griffkraft", "kg", 1.0f, 2, 10, 15, 8)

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
        add("PPL", "2", "Tag 2 – Pull", "Unterarm-Curls (Handgelenkbeugen KH)", "Unterarm & Griffkraft", "kg", 1.0f, 2, 10, 15, 7)

        add("PPL", "3", "Tag 3 – Legs", "Rumänisches Kreuzheben Langhantel (RDL)", "Hamstrings", "kg", 2.5f, 2, 6, 9, 1)
        add("PPL", "3", "Tag 3 – Legs", "Bulgarian Split Squat Kurzhantel", "Quads", "kg", 2.0f, 2, 6, 9, 2)
        add("PPL", "3", "Tag 3 – Legs", "Beinpresse sitzend", "Quads", "lbs", 10.0f, 2, 8, 10, 3)
        add("PPL", "3", "Tag 3 – Legs", "Beinbeugen sitzend Maschine", "Hamstrings", "lbs", 5.0f, 2, 8, 12, 4)
        add("PPL", "3", "Tag 3 – Legs", "Hüftadduktion Maschine", "Adduktoren", "lbs", 5.0f, 2, 8, 12, 5)
        add("PPL", "3", "Tag 3 – Legs", "Hüftabduktion Maschine", "Abduktoren", "lbs", 5.0f, 2, 8, 12, 6)
        add("PPL", "3", "Tag 3 – Legs", "Wadenheben stehend Kurzhantel", "Waden", "kg", 2.0f, 2, 8, 12, 7)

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
        add("PP_GK", "2", "Tag 2 – Pull", "Reverse Unterarm-Curls (Handgelenkstrecken)", "Unterarm & Griffkraft", "kg", 1.0f, 2, 10, 15, 7)

        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Rumänisches Kreuzheben Langhantel (RDL)", "Hamstrings", "kg", 2.5f, 2, 6, 9, 1)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Bulgarian Split Squat Kurzhantel", "Quads", "kg", 2.0f, 2, 6, 9, 2)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Schrägbankdrücken Kurzhantel", "Obere Brust", "kg", 2.0f, 2, 6, 9, 3)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Klimmzüge (Pull-ups)", "Latissimus", "kg", 1.25f, 2, 6, 9, 4)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Hüftadduktion Maschine", "Adduktoren", "lbs", 5.0f, 2, 8, 12, 5)
        add("PP_GK", "3", "Tag 3 – Ganzkörper", "Wadenheben stehend Kurzhantel", "Waden", "kg", 2.0f, 2, 8, 12, 6)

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
        add("GK_3X", "2", "Tag 2 – GK B", "Unterarm-Curls (Handgelenkbeugen KH)", "Unterarm & Griffkraft", "kg", 1.0f, 2, 10, 15, 7)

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
            ingredientsText = "220 g mageres Rinderfaschiertes (7% Fett)\n220 g Süßkartoffelwürfel\n80 g Eisbergsalat & Essiggurkerl\n35 g Feta light\n100 g Skyr + 1 TL Senf + Paprikapulver + 10 g Kürbiskerne",
            stepsText = "Süßkartoffelwürfel bei 200 °C Umluft 20 Min. backen.\nFaschiertes anbraten und würzen.\nSauce anrühren und alles in einer Bowl anrichten."
        ),
        RecipeEntity(
            title = "High-Protein Shakshuka mit Feta & Skyr",
            category = "Frühstück",
            prepMinutes = 18,
            calories = 540,
            protein = 44f,
            carbs = 32f,
            fat = 24f,
            ingredientsText = "3 Eier (Größe L) + 100 ml Eiklar\n250 g gehackte Tomaten (Dose)\n1 rote Paprika & 1 kleine Zwiebel\n40 g Feta light & 80 g Skyr",
            stepsText = "Gemüse und Tomaten einköcheln.\nEier + Eiklar stocken lassen.\nMit Feta und Skyr toppen."
        ),
        RecipeEntity(
            title = "Thermomix Creamy Chicken & Basmati Bowl",
            category = "Meal Prep",
            prepMinutes = 22,
            calories = 660,
            protein = 64f,
            carbs = 72f,
            fat = 11f,
            ingredientsText = "230 g Hühnerbrustfilet\n90 g Basmatireis (trocken)\n120 g Brokkoliröschen\n80 g Frischkäse light",
            stepsText = "Reis und Brokkoli garen.\nHühnerbrust anbraten und cremig einkochen.\nAnrichten."
        ),
        RecipeEntity(
            title = "Post-Workout Protein Rice Pudding",
            category = "Pre/Post-Workout",
            prepMinutes = 8,
            calories = 510,
            protein = 46f,
            carbs = 68f,
            fat = 5f,
            ingredientsText = "75 g Instant-Reispudding\n40 g Whey Isolat\n150 g Skyr natur\n100 g Beeren & Zimt",
            stepsText = "Reispudding quellen lassen.\nWhey und Skyr unterrühren und mit Beeren toppen."
        ),
        RecipeEntity(
            title = "Puten-Süßkartoffel-Pfanne mit Spiegelei",
            category = "Quick",
            prepMinutes = 15,
            calories = 620,
            protein = 58f,
            carbs = 52f,
            fat = 18f,
            ingredientsText = "200 g Putenschnitzel\n200 g Süßkartoffelwürfel\n2 Spiegeleier\n1 Handvoll Babyspinat",
            stepsText = "Pute und Süßkartoffel anbraten.\nSpinat mitschwenken und mit Spiegeleiern servieren."
        ),
        RecipeEntity(
            title = "Overnight Skyr Cheesecake Bowl",
            category = "Frühstück",
            prepMinutes = 5,
            calories = 460,
            protein = 52f,
            carbs = 44f,
            fat = 7f,
            ingredientsText = "300 g Skyr natur\n25 g Whey Isolat\n40 g Haferflocken\n80 g Himbeeren",
            stepsText = "Skyr, Whey und Haferflocken verrühren.\nKalt stellen und mit Himbeeren toppen."
        )
    )

    fun defaultSavedFoods(): List<SavedFoodEntity> = listOf(
        SavedFoodEntity(name = "Skyr Natur (0,2% Fett)", brand = "Milbona / Spar", kcalPer100g = 62f, proteinPer100g = 11.0f, carbsPer100g = 4.0f, fatPer100g = 0.2f, defaultPortionGrams = 250f, isPinned = true),
        SavedFoodEntity(name = "Rühl24 Whey Isolat 90", brand = "Rühl24", kcalPer100g = 368f, proteinPer100g = 88.0f, carbsPer100g = 1.5f, fatPer100g = 1.0f, defaultPortionGrams = 35f, isPinned = true),
        SavedFoodEntity(name = "Haferflocken zart", brand = "Standard", kcalPer100g = 372f, proteinPer100g = 13.5f, carbsPer100g = 58.7f, fatPer100g = 7.0f, defaultPortionGrams = 80f, isPinned = true),
        SavedFoodEntity(name = "Protein-Müsli Knusper", brand = "Eigenes / Scan", kcalPer100g = 385f, proteinPer100g = 24.0f, carbsPer100g = 48.0f, fatPer100g = 9.5f, defaultPortionGrams = 80f, isPinned = true)
    )

    fun defaultComboMeals(): List<ComboMealEntity> = listOf(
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
