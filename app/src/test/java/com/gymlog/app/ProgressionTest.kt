package com.gymlog.app

import com.gymlog.app.ai.buildTrainingContext
import com.gymlog.app.data.Exercise
import com.gymlog.app.data.ExerciseType
import com.gymlog.app.data.SetHistoryRow
import com.gymlog.app.data.SetType
import com.gymlog.app.data.Workout
import com.gymlog.app.data.WorkoutExercise
import com.gymlog.app.data.WorkoutExerciseFull
import com.gymlog.app.data.WorkoutFull
import com.gymlog.app.data.WorkoutSet
import com.gymlog.app.data.GymState
import com.gymlog.app.data.GymStore
import com.gymlog.app.data.defaultDumbbells
import com.gymlog.app.data.dumbbellLadderKg
import com.gymlog.app.data.dumbbellMultiplier
import com.gymlog.app.domain.SuggestKind
import com.gymlog.app.domain.buildSessions
import com.gymlog.app.domain.learnIncrement
import com.gymlog.app.domain.suggestNext
import com.gymlog.app.i18n.En
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private val day = 86_400_000L
    private var id = 1L

    /** Uma sessão no dia [d] com as séries (peso, reps). */
    private fun session(d: Long, vararg sets: Pair<Double, Int>) = sets.map { (w, r) ->
        SetHistoryRow(d, "W$d", d * day, id++, w, r, 0, SetType.NORMAL)
    }

    private fun suggest(
        rows: List<SetHistoryRow>, equipment: String = "barbell", now: Long? = null, target: Int? = null, ladder: List<Double>? = null,
    ) = suggestNext(
        ExerciseType.WEIGHT_REPS, equipment, buildSessions(rows), false,
        targetReps = target, now = now ?: (rows.maxOf { it.startTime } + 3 * day), ladder = ladder,
    )!!

    /** Halteres comuns registados como a soma dos dois (2 × 10 kg = 20 kg). */
    private val sumLadder = defaultDumbbells(false).map { it * 2 }

    @Test fun moreRepsWhenBelowTopOfRange() {
        val s = suggest(session(1, 80.0 to 10, 80.0 to 9, 80.0 to 8))
        assertEquals(SuggestKind.REPS, s.kind)
        assertEquals(80.0, s.weight, 1e-9)
        assertEquals(9, s.reps)
    }

    @Test fun increaseWeightWhenAllSetsHitTop() {
        val s = suggest(session(1, 80.0 to 12, 80.0 to 12, 80.0 to 12))
        assertEquals(SuggestKind.UP, s.kind)
        assertEquals(82.5, s.weight, 1e-9)
        // Reps estimadas pelo 1RM: 80×12 → 112 kg; a 82,5 kg ≈ 10 reps
        assertEquals(10, s.reps)
        val db = suggest(session(1, 20.0 to 12, 20.0 to 12), equipment = "dumbbell")
        assertEquals(22.0, db.weight, 1e-9)
    }

    @Test fun strengthRangeKeepsReps() {
        val s = suggest(session(1, 100.0 to 5, 100.0 to 5, 100.0 to 5))
        assertEquals(SuggestKind.UP, s.kind)
        assertEquals(102.5, s.weight, 1e-9)
        assertEquals(5, s.reps)
    }

    @Test fun routineTargetDefinesRange() {
        // Objetivo de 10 reps na rotina: 10,10,10 já chega para subir
        val s = suggest(session(1, 50.0 to 10, 50.0 to 10, 50.0 to 10), target = 10)
        assertEquals(SuggestKind.UP, s.kind)
    }

    @Test fun deloadOnlyWhenReallyStalled() {
        val rows = session(1, 100.0 to 6) + session(4, 100.0 to 6) + session(8, 100.0 to 6) + session(11, 100.0 to 6)
        val s = suggest(rows)
        assertEquals(SuggestKind.DELOAD, s.kind)
        assertEquals(90.0, s.weight, 1e-9)
        assertEquals(6, s.reps)
    }

    /** Caso real: mais repetições com o mesmo peso é progresso, não estagnação. */
    @Test fun moreRepsAtSameWeightIsProgress() {
        val rows = session(1, 60.0 to 11, 60.0 to 11, 60.0 to 12) +
            session(7, 60.0 to 11, 60.0 to 12, 60.0 to 10) +
            session(14, 60.0 to 11, 60.0 to 11, 60.0 to 11) +
            session(21, 60.0 to 12, 60.0 to 12, 60.0 to 12)
        val s = suggest(rows, equipment = "cable")
        assertEquals(SuggestKind.UP, s.kind)
        assertTrue(s.weight > 60.0)
    }

    /** Caso real (curl 18 kg): as reps desceram mas a última sessão melhorou → nada de alívio. */
    @Test fun noDeloadRightAfterImprovement() {
        val rows = session(1, 18.0 to 15, 18.0 to 15) + session(5, 18.0 to 15, 18.0 to 11) +
            session(9, 18.0 to 13, 18.0 to 10) + session(13, 18.0 to 12, 18.0 to 12, 18.0 to 12)
        assertNotEquals(SuggestKind.DELOAD, suggest(rows, equipment = "dumbbell", target = 15).kind)
    }

    /** Caso real: depois de baixares o peso tu mesmo, não volta a pedir para baixar. */
    @Test fun noDeloadAfterVoluntaryDrop() {
        val rows = session(1, 18.0 to 12, 18.0 to 13, 18.0 to 12) +
            session(5, 18.0 to 12, 18.0 to 12, 18.0 to 8) +
            session(8, 18.0 to 12, 18.0 to 13, 18.0 to 12) +
            session(14, 16.0 to 10, 16.0 to 10, 16.0 to 10) +
            session(20, 16.0 to 10, 16.0 to 11, 16.0 to 10)
        val s = suggest(rows, equipment = "dumbbell")
        assertNotEquals(SuggestKind.DELOAD, s.kind)
    }

    /** Caso real: uma pausa de meses não é estagnação; sugere retomar onde ficaste. */
    @Test fun resumeAfterBreak() {
        val rows = session(1, 32.0 to 12) + session(8, 32.0 to 12) + session(15, 32.0 to 12)
        val s = suggest(rows, equipment = "dumbbell", now = 90 * day)
        assertEquals(SuggestKind.RESUME, s.kind)
        assertEquals(32.0, s.weight, 1e-9)
    }

    /** Caso real: máquinas que sobem 2,25 kg (5 lb) — a sugestão segue esse degrau. */
    @Test fun learnsMachineIncrement() {
        assertEquals(2.25, learnIncrement(listOf(27.0, 29.25, 31.5, 33.75), 2.5), 1e-9)
        assertEquals(2.5, learnIncrement(listOf(40.0), 2.5), 1e-9)
        // Um registo isolado (44 → 44,5) não define o degrau; o que se repete é 2,5
        assertEquals(2.5, learnIncrement(listOf(44.0, 44.5, 47.0, 49.5), 1.0), 1e-9)
        // Arredondamentos de libras (2,0 / 2,2 / 2,3) juntam-se num só degrau
        assertEquals(2.2, learnIncrement(listOf(51.8, 53.8, 56.0, 58.3), 2.5), 1e-9)
        val rows = session(1, 29.25 to 12) + session(5, 31.5 to 12) + session(9, 33.75 to 12, 33.75 to 12)
        val s = suggest(rows, equipment = "machine")
        assertEquals(36.0, s.weight, 1e-9)
    }

    @Test fun noHistoryNoSuggestion() {
        assertNull(suggestNext(ExerciseType.WEIGHT_REPS, "barbell", emptyList(), false))
    }

    @Test fun trainingContextContainsSets() {
        val ex = Exercise(id = 1, name = "x", muscle = "chest", equipment = "barbell", nameKey = "bench_bb")
        val w = WorkoutFull(
            Workout(id = 7, name = "Push A", startTime = 1_700_000_000_000, endTime = 1_700_003_600_000),
            listOf(
                WorkoutExerciseFull(
                    WorkoutExercise(id = 1, workoutId = 7, exerciseId = 1, position = 0), ex,
                    listOf(WorkoutSet(id = 1, workoutExerciseId = 1, position = 0, weight = 80.0, reps = 8, completed = true)),
                )
            ),
        )
        val txt = buildTrainingContext(listOf(w), emptyList(), En, false, 7)
        assertTrue(txt, txt.contains("Bench Press (Barbell): 80x8"))
        assertTrue(txt.contains("WORKOUT THE USER IS ASKING ABOUT"))
        assertTrue(txt.contains("Push A"))
    }

    /** Caso real: elevações laterais com 2 × 10 kg; o halter seguinte é 12 kg (24 no total), não 11. */
    @Test fun dumbbellsOnlySuggestExistingWeights() {
        val rows = session(1, 20.0 to 12, 20.0 to 12, 20.0 to 12) + session(5, 20.0 to 13, 20.0 to 13, 20.0 to 13)
        val s = suggest(rows, equipment = "dumbbell", ladder = sumLadder)
        // Salto de 20 para 24 kg (20%) é grande: primeiro mais repetições
        assertEquals(SuggestKind.REPS, s.kind)
        assertEquals(20.0, s.weight, 1e-9)
        assertEquals(14, s.reps)
    }

    @Test fun bigJumpAfterEnoughReps() {
        // Antes: 2 × 9 kg a 12 reps; agora 2 × 10 kg, já com as repetições extra
        val rows = session(1, 18.0 to 12, 18.0 to 12) + session(4, 18.0 to 12, 18.0 to 12) +
            session(8, 20.0 to 12, 20.0 to 12) + session(12, 20.0 to 14, 20.0 to 14) + session(16, 20.0 to 16, 20.0 to 16, 20.0 to 16)
        val s = suggest(rows, equipment = "dumbbell", ladder = sumLadder)
        assertEquals(SuggestKind.UP, s.kind)
        assertEquals(24.0, s.weight, 1e-9)
        assertEquals(8, s.reps)
    }

    @Test fun smallJumpKeepsNormalRange() {
        // 2 × 5 → 2 × 6 kg com 12 reps? 10 → 12 kg é 20%: mais reps. Já 2 × 30 → 2 × 32,5 (8%) sobe logo às 12.
        val rows = session(1, 60.0 to 12, 60.0 to 12, 60.0 to 12)
        val s = suggest(rows, equipment = "dumbbell", ladder = sumLadder)
        assertEquals(SuggestKind.UP, s.kind)
        assertEquals(65.0, s.weight, 1e-9)
    }

    @Test fun ladderForSingleDumbbellExercises() {
        val gym = GymStore.defaultGym(false)
        val two = Exercise(id = 1, name = "x", muscle = "shoulders", equipment = "dumbbell", nameKey = "lateral_raise_db")
        val one = Exercise(id = 2, name = "y", muscle = "back", equipment = "dumbbell", nameKey = "one_arm_row_db")
        val state = GymState(listOf(gym), gym.id, emptyMap(), dumbbellSum = true)
        assertTrue(24.0 in dumbbellLadderKg(state, two)!!)
        assertTrue(22.0 !in dumbbellLadderKg(state, two)!!)
        assertTrue(11.0 !in dumbbellLadderKg(state, one)!!)
        assertTrue(12.0 in dumbbellLadderKg(state, one)!!)
        assertNull(dumbbellLadderKg(state, two.copy(equipment = "barbell")))
    }

    /** Com o objetivo da rotina (12), as repetições extra não mudam a gama. */
    @Test fun routineTargetWithBigJump() {
        val rows = session(1, 20.0 to 13, 20.0 to 13) + session(5, 20.0 to 15, 20.0 to 15) + session(9, 20.0 to 16, 20.0 to 16)
        val s = suggest(rows, equipment = "dumbbell", ladder = sumLadder, target = 12)
        assertEquals(SuggestKind.UP, s.kind)
        assertEquals(24.0, s.weight, 1e-9)
    }

    /** No topo da gama mas com um salto grande à frente: mais reps, nunca alívio. */
    @Test fun noDeloadWhileExtendingReps() {
        val rows = session(1, 20.0 to 12, 20.0 to 12) + session(4, 20.0 to 12, 20.0 to 12) +
            session(8, 20.0 to 12, 20.0 to 12) + session(11, 20.0 to 12, 20.0 to 12)
        val s = suggest(rows, equipment = "dumbbell", ladder = sumLadder, target = 12)
        assertEquals(SuggestKind.REPS, s.kind)
        assertEquals(13, s.reps)
    }

    /** Escolha por exercício: "de um halter" ou "dos dois" sobrepõe-se ao valor por defeito. */
    @Test fun perExerciseDumbbellCount() {
        val gym = GymStore.defaultGym(false)
        val lateral = Exercise(id = 7, name = "x", muscle = "shoulders", equipment = "dumbbell", nameKey = "lateral_raise_db")
        val base = GymState(listOf(gym), gym.id, emptyMap(), dumbbellSum = false)
        assertEquals(1, dumbbellMultiplier(base, lateral))
        val both = base.copy(dumbbellCounts = mapOf(7L to 2))
        assertEquals(2, dumbbellMultiplier(both, lateral))
        assertTrue(24.0 in dumbbellLadderKg(both, lateral)!!)
        val one = both.copy(dumbbellSum = true, dumbbellCounts = mapOf(7L to 1))
        assertEquals(1, dumbbellMultiplier(one, lateral))
        assertEquals(both, GymStore.fromJson(GymStore.toJson(both)))
    }

    /** Aumento proporcional ao peso: leg press a 200 kg sobe ~5%, supino a 80 kg ~2,5%. */
    @Test fun proportionalIncrease() {
        assertEquals(210.0, com.gymlog.app.domain.nextWeight(200.0, 2.5, com.gymlog.app.domain.targetJumpPct("quads"), null), 1e-9)
        assertEquals(82.5, com.gymlog.app.domain.nextWeight(80.0, 2.5, com.gymlog.app.domain.targetJumpPct("chest"), null), 1e-9)
        // Nunca menos de um degrau
        assertEquals(22.5, com.gymlog.app.domain.nextWeight(20.0, 2.5, 0.025, null), 1e-9)
        // Com halteres, o primeiro halter que chega ao alvo
        assertEquals(24.0, com.gymlog.app.domain.nextWeight(20.0, 2.0, 0.025, sumLadder), 1e-9)
        val rows = session(1, 200.0 to 12, 200.0 to 12, 200.0 to 12)
        val s = suggestNext(
            ExerciseType.WEIGHT_REPS, "machine", buildSessions(rows), false, now = 4 * day, muscle = "quads",
        )!!
        assertEquals(SuggestKind.UP, s.kind)
        assertEquals(210.0, s.weight, 1e-9)
    }
}
