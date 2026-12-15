package at.lukaechen.nplanner

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

// ---------- NPlanner Exercise JSON Format (NPEF-1) & KI-Prompt ----------

internal const val NPEF_FORMAT_ID = "nplanner.exercise.v1"

internal fun buildAiExercisePrompt(): String = """
Erstelle für meine Fitness-App NPlanner eine oder mehrere Übungen im unverwechselbaren JSON-Format "$NPEF_FORMAT_ID".
Antworte ausschließlich mit einem gültigen JSON-Codeblock (ohne zusätzlichen Text davor oder danach), damit ich ihn direkt in die App importieren kann.

Regeln für "kind":
- "WEIGHT": Übung mit Zusatzgewicht (z. B. Bankdrücken, Kniebeugen mit Langhantel) -> setze "targetWeightKg" (Zahl) und "targetReps" (Ganzzahl), "targetSeconds": 0.
- "BODYWEIGHT": Übung mit eigenem Körpergewicht (z. B. Liegestütze, Klimmzüge) -> setze "targetReps" (Ganzzahl), "targetWeightKg": 0, "targetSeconds": 0.
- "TIMED": Zeitbasierte Übung oder Challenge (z. B. Plank 60 Sek. oder 30 Liegestütze in 45 Sek.) -> setze "targetSeconds" (Ganzzahl) und optional "targetReps" (1 bei reinem Halten, oder Ziel-Wiederholungen in dieser Zeit), "targetWeightKg": 0.

Schema:
```json
{
  "format": "$NPEF_FORMAT_ID",
  "exercises": [
    {
      "name": "Name der Übung",
      "muscle": "Hauptmuskelgruppe (z. B. Brust, Rücken, Beine, Schultern, Core)",
      "kind": "WEIGHT",
      "description": "Kurze, präzise Zusammenfassung der Übung und Zielsetzung.",
      "steps": [
        "Schritt 1: Ausgangsposition einnehmen.",
        "Schritt 2: Kontrollierte Ausführung.",
        "Schritt 3: Saubere Rückkehr in die Startposition."
      ],
      "targetWeightKg": 60.0,
      "targetReps": 8,
      "targetSeconds": 0
    }
  ]
}
```

Erstelle jetzt bitte den JSON-Block für folgende Übung(en):
[HIER ÜBUNGSNAME(N) EINFÜGEN]
""".trimIndent()

internal fun parseNpefExercises(rawInput: String): Result<List<Exercise>> = runCatching {
    val cleaned = rawInput
        .trim()
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()

    val rootObj = if (cleaned.startsWith("[")) {
        JSONObject().put("format", NPEF_FORMAT_ID).put("exercises", JSONArray(cleaned))
    } else {
        val obj = JSONObject(cleaned)
        if (!obj.has("exercises") && obj.has("name")) {
            JSONObject().put("format", NPEF_FORMAT_ID).put("exercises", JSONArray().put(obj))
        } else {
            obj
        }
    }

    val format = rootObj.optString("format", NPEF_FORMAT_ID)
    require(format == NPEF_FORMAT_ID) {
        "Unbekanntes Dateiformat „${format}“. Erwartet wird „${NPEF_FORMAT_ID}“."
    }

    val arr = rootObj.getJSONArray("exercises")
    require(arr.length() > 0) { "Keine Übungen im JSON gefunden." }

    (0 until arr.length()).map { idx ->
        val o = arr.getJSONObject(idx)
        val name = o.optString("name", "").trim()
        require(name.isNotBlank()) { "Übung #${idx + 1} hat keinen Namen." }
        val kind = runCatching {
            ExerciseKind.valueOf(o.optString("kind", "WEIGHT").uppercase(Locale.ROOT))
        }.getOrDefault(ExerciseKind.WEIGHT)
        val stepsArr = o.optJSONArray("steps")
        val stepsList = if (stepsArr != null) {
            (0 until stepsArr.length()).mapNotNull { i -> stepsArr.optString(i, "").trim().takeIf { it.isNotEmpty() } }
        } else {
            emptyList()
        }
        Exercise(
            id = UUID.randomUUID().toString(),
            name = name.take(60),
            muscle = o.optString("muscle", "Ganzkörper").ifBlank { "Ganzkörper" }.take(32),
            primaryMuscleId = o.optString("primaryMuscleId", ""),
            secondaryMuscleIds = o.optJSONArray("secondaryMuscleIds")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            } ?: emptyList(),
            kind = kind,
            description = o.optString("description", "").trim().take(400),
            steps = stepsList,
            targetWeightKg = o.optDouble("targetWeightKg", 20.0).toFloat().coerceIn(0f, 500f),
            targetReps = o.optInt("targetReps", 10).coerceIn(1, 500),
            targetSeconds = o.optInt("targetSeconds", 45).coerceIn(1, 3600),
            mediaPath = o.optString("mediaUrl", "").takeIf { validatedMediaUrl(it) != null } ?: "",
            mediaIsVideo = o.optBoolean("mediaIsVideo", false)
        )
    }
}

internal fun exportNpefJson(exercises: List<Exercise>): String {
    val arr = JSONArray()
    exercises.forEach { ex ->
        arr.put(
            JSONObject()
                .put("name", ex.name)
                .put("muscle", ex.muscle)
                    .put("primaryMuscleId", ex.primaryMuscleId)
                    .put("secondaryMuscleIds", JSONArray(ex.secondaryMuscleIds))
                .put("kind", ex.kind.name)
                .put("description", ex.description)
                .put("steps", JSONArray(ex.steps))
                .put("targetWeightKg", ex.targetWeightKg.toDouble())
                .put("targetReps", ex.targetReps)
                .put("targetSeconds", ex.targetSeconds)
                .put("mediaUrl", ex.mediaPath.takeIf { validatedMediaUrl(it) != null } ?: "")
                .put("mediaIsVideo", ex.mediaIsVideo)
        )
    }
    return JSONObject()
        .put("format", NPEF_FORMAT_ID)
        .put("exercises", arr)
        .toString(2)
}
