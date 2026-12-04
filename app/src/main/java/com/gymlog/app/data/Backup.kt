package com.gymlog.app.data

import androidx.room.withTransaction
import com.gymlog.app.i18n.Catalog
import org.json.JSONArray
import org.json.JSONObject

/** Cópia de segurança completa em JSON (exportar / importar). */
object Backup {
    private const val APP = "GymLog"
    private const val VERSION = 2

    suspend fun export(db: AppDatabase, gyms: GymStore? = null): String {
        val d = db.backupDao()
        val root = JSONObject()
        root.put("app", APP)
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("exercises", arr(d.exercises()) {
            JSONObject().put("id", it.id).put("name", it.name).put("muscle", it.muscle)
                .put("equipment", it.equipment).put("type", it.type.name).put("isCustom", it.isCustom)
                .put("nameKey", it.nameKey ?: JSONObject.NULL)
        })
        root.put("workouts", arr(d.workouts()) {
            JSONObject().put("id", it.id).put("name", it.name).put("startTime", it.startTime)
                .put("endTime", it.endTime ?: JSONObject.NULL).put("notes", it.notes)
                .put("routineId", it.routineId ?: JSONObject.NULL)
        })
        root.put("workoutExercises", arr(d.workoutExercises()) {
            JSONObject().put("id", it.id).put("workoutId", it.workoutId).put("exerciseId", it.exerciseId)
                .put("position", it.position).put("restSeconds", it.restSeconds).put("notes", it.notes)
        })
        root.put("sets", arr(d.sets()) {
            JSONObject().put("id", it.id).put("workoutExerciseId", it.workoutExerciseId).put("position", it.position)
                .put("weight", it.weight).put("reps", it.reps).put("durationSec", it.durationSec)
                .put("type", it.type.name).put("completed", it.completed)
                .put("completedAt", it.completedAt ?: JSONObject.NULL)
        })
        root.put("routines", arr(d.routines()) {
            JSONObject().put("id", it.id).put("name", it.name).put("notes", it.notes).put("createdAt", it.createdAt)
        })
        root.put("routineExercises", arr(d.routineExercises()) {
            JSONObject().put("id", it.id).put("routineId", it.routineId).put("exerciseId", it.exerciseId)
                .put("position", it.position).put("sets", it.sets).put("reps", it.reps)
                .put("weight", it.weight).put("restSeconds", it.restSeconds)
        })
        root.put("bodyWeights", arr(d.bodyWeights()) {
            JSONObject().put("id", it.id).put("date", it.date).put("weightKg", it.weightKg)
        })
        root.put("measurements", arr(d.measurements()) {
            JSONObject().put("id", it.id).put("date", it.date).put("type", it.type).put("value", it.value)
        })
        root.put("measurementTypes", arr(d.measurementTypes()) {
            JSONObject().put("id", it.id).put("name", it.name).put("percent", it.percent)
        })
        gyms?.let { root.put("gyms", GymStore.toJson(it.current)) }
        return root.toString()
    }

    /** Substitui todos os dados pelos da cópia. Lança exceção se o ficheiro for inválido. */
    suspend fun import(db: AppDatabase, json: String, gyms: GymStore? = null) {
        val root = JSONObject(json)
        require(root.optString("app") == APP) { "Not a GymLog backup" }

        val legacy = root.optInt("version", 1) < 2
        val exercises = objs(root, "exercises").map {
            val name = it.getString("name")
            val custom = it.optBoolean("isCustom")
            val muscle = it.getString("muscle")
            val equip = it.getString("equipment")
            Exercise(
                id = it.getLong("id"), name = name,
                muscle = if (legacy) Catalog.legacyMuscleKeys[muscle] ?: muscle else muscle,
                equipment = if (legacy) Catalog.legacyEquipmentKeys[equip] ?: equip else equip,
                type = ExerciseType.valueOf(it.getString("type")),
                isCustom = custom,
                nameKey = when {
                    !it.isNull("nameKey") && it.has("nameKey") -> it.getString("nameKey")
                    legacy && !custom -> Catalog.legacyExerciseKeys[name]
                    else -> null
                },
            )
        }
        val workouts = objs(root, "workouts").map {
            Workout(
                id = it.getLong("id"), name = it.getString("name"), startTime = it.getLong("startTime"),
                endTime = if (it.isNull("endTime")) null else it.getLong("endTime"), notes = it.optString("notes"),
                routineId = if (it.isNull("routineId")) null else it.getLong("routineId"),
            )
        }
        val wes = objs(root, "workoutExercises").map {
            WorkoutExercise(
                id = it.getLong("id"), workoutId = it.getLong("workoutId"), exerciseId = it.getLong("exerciseId"),
                position = it.getInt("position"), restSeconds = it.optInt("restSeconds", 90), notes = it.optString("notes"),
            )
        }
        val sets = objs(root, "sets").map {
            WorkoutSet(
                id = it.getLong("id"), workoutExerciseId = it.getLong("workoutExerciseId"), position = it.getInt("position"),
                weight = it.optDouble("weight", 0.0), reps = it.optInt("reps"), durationSec = it.optInt("durationSec"),
                type = SetType.valueOf(it.optString("type", "NORMAL")), completed = it.optBoolean("completed"),
                completedAt = if (!it.has("completedAt") || it.isNull("completedAt")) null else it.getLong("completedAt"),
            )
        }
        val routines = objs(root, "routines").map {
            Routine(id = it.getLong("id"), name = it.getString("name"), notes = it.optString("notes"), createdAt = it.optLong("createdAt"))
        }
        val res = objs(root, "routineExercises").map {
            RoutineExercise(
                id = it.getLong("id"), routineId = it.getLong("routineId"), exerciseId = it.getLong("exerciseId"),
                position = it.getInt("position"), sets = it.optInt("sets", 3), reps = it.optInt("reps", 10),
                weight = it.optDouble("weight", 0.0), restSeconds = it.optInt("restSeconds", 90),
            )
        }
        val bws = objs(root, "bodyWeights").map {
            BodyWeight(id = it.getLong("id"), date = it.getLong("date"), weightKg = it.getDouble("weightKg"))
        }

        val measurements = objs(root, "measurements").map {
            Measurement(id = it.getLong("id"), date = it.getLong("date"), type = it.getString("type"), value = it.getDouble("value"))
        }
        val measurementTypes = objs(root, "measurementTypes").map {
            MeasurementType(id = it.getLong("id"), name = it.getString("name"), percent = it.optBoolean("percent"))
        }

        val d = db.backupDao()
        db.withTransaction {
            d.clearSets(); d.clearWorkoutExercises(); d.clearWorkouts()
            d.clearRoutineExercises(); d.clearRoutines(); d.clearBodyWeights(); d.clearExercises()
            d.clearMeasurements(); d.clearMeasurementTypes()
            // As rotinas entram antes dos treinos (os treinos podem apontar para uma rotina)
            val routineIds = routines.map { it.id }.toSet()
            d.insertExercises(exercises)
            d.insertRoutines(routines)
            d.insertRoutineExercises(res)
            d.insertWorkouts(workouts.map { if (it.routineId != null && it.routineId !in routineIds) it.copy(routineId = null) else it })
            d.insertWorkoutExercises(wes)
            d.insertSets(sets)
            d.insertBodyWeights(bws)
            d.insertMeasurementTypes(measurementTypes)
            d.insertMeasurements(measurements)
        }
        root.optJSONObject("gyms")?.let { g -> runCatching { GymStore.fromJson(g) }.getOrNull()?.let { gyms?.replaceAll(it) } }
    }

    private fun <T> arr(items: List<T>, f: (T) -> JSONObject) = JSONArray().apply { items.forEach { put(f(it)) } }

    private fun objs(root: JSONObject, key: String): List<JSONObject> {
        val a = root.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }
    }
}
