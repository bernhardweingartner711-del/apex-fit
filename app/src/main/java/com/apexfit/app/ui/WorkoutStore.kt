package com.apexfit.app.ui

import androidx.room.withTransaction
import com.apexfit.app.data.*
import com.apexfit.app.domain.WorkoutRules
import com.apexfit.app.health.HealthConnectManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

// The snapshot keeps temporary substitutions independent of the saved routine.
internal fun encodePlan(rows: List<WorkoutTemplateEntity>): String = JSONArray().apply {
    rows.forEach { r ->
        put(JSONArray().put(r.id).put(r.splitType).put(r.dayCode).put(r.dayTitle).put(r.exerciseName)
            .put(r.muscleGroup).put(r.targetSets).put(r.repMin).put(r.repMax).put(r.unit)
            .put(r.weightStep.toDouble()).put(r.setupNote).put(r.orderIndex).put(r.restSeconds).put(r.partnerId))
    }
}.toString()

internal fun Session.rows(): List<WorkoutTemplateEntity> {
    val data = JSONArray(plan)
    return List(data.length()) { i ->
        val r = data.getJSONArray(i)
        WorkoutTemplateEntity(r.getLong(0), r.getString(1), r.getString(2), r.getString(3),
            r.getString(4), r.getString(5), r.getInt(6), r.getInt(7), r.getInt(8), r.getString(9),
            r.getDouble(10).toFloat(), r.getString(11), r.getInt(12), r.getInt(13), r.getLong(14))
    }
}

data class Recap(val title: String, val seconds: Long, val sets: Int, val reps: Int, val kg: Double, val records: Int)

class WorkoutStore(
    private val db: ApexDatabase, private val scope: CoroutineScope,
    private val health: HealthConnectManager,
    private val timer: (Long, String) -> Unit, private val notifyUser: (String) -> Unit
) {
    private val dao = db.dao()
    val active = dao.observeActive().stateIn(scope, SharingStarted.Eagerly, null)
    val recap = MutableStateFlow<Recap?>(null)
    val busy = MutableStateFlow(false)

    init {
        scope.launch {
            val current = dao.activeNow()
            if (current != null && current.restUntil > System.currentTimeMillis())
                timer(current.restUntil, current.rows()[current.cursor].exerciseName)
        }
    }

    private class Transaction {
        var after: () -> Unit = {}
    }

    private fun edit(block: suspend Transaction.() -> Unit) {
        if (busy.value) return
        busy.value = true
        scope.launch {
            try {
                val tx = Transaction()
                db.withTransaction { tx.block() }
                tx.after()
            }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { notifyUser("Speichern fehlgeschlagen. Bitte erneut versuchen.") }
            finally { busy.value = false }
        }
    }

    fun begin(rows: List<WorkoutTemplateEntity>) = edit {
        if (rows.isEmpty() || dao.activeNow() != null) return@edit
        dao.start(Session(UUID.randomUUID().toString(), System.currentTimeMillis(),
            title = rows.first().dayTitle, plan = encodePlan(rows)))
    }

    fun select(session: Session, index: Int) = edit {
        val current = dao.activeNow() ?: return@edit
        if (current.id == session.id && index in current.rows().indices)
            dao.save(current.copy(cursor = index))
    }

    fun swap(session: Session, ex: WorkoutTemplateEntity, item: ExerciseCatalogEntity) = edit {
        val current = dao.activeNow() ?: return@edit
        if (current.id != session.id || dao.sessionSets(current.id).any { it.templateId == ex.id }) return@edit
        val rows = current.rows().map { row -> if (row.id != ex.id) row else row.copy(
            exerciseName = item.name, muscleGroup = item.muscleGroup, unit = item.defaultUnit,
            weightStep = item.defaultWeightStep, setupNote = item.setupNote
        ) }
        dao.save(current.copy(plan = encodePlan(rows)))
    }

    fun arrange(rows: List<WorkoutTemplateEntity>, session: Session? = null) = edit {
        if (session == null) dao.updateTemplates(rows)
        else {
            val current = dao.activeNow() ?: return@edit
            if (current.id != session.id) return@edit
            val focus = current.rows()[current.cursor].id
            dao.save(current.copy(plan = encodePlan(rows), cursor = rows.indexOfFirst { it.id == focus }.coerceAtLeast(0)))
        }
    }

    fun add(session: Session, ex: WorkoutTemplateEntity, expected: Int, weight: Float, reps: Int, rir: Int) = edit {
        val current = dao.activeNow() ?: return@edit
        if (session != current || !weight.isFinite() || weight < 0 || reps !in 1..999 || rir !in 0..10) return@edit
        val rows = current.rows()
        if (rows[current.cursor] != ex) return@edit
        val prior = dao.sessionSets(current.id)
        val count = prior.count { it.templateId == ex.id }
        if (count != expected || count >= ex.targetSets) return@edit
        val day = Instant.ofEpochMilli(current.started).atZone(ZoneId.systemDefault()).toLocalDate()
        val set = WorkoutSetEntity(date = day.toString(), splitType = ex.splitType, dayCode = ex.dayCode,
            exerciseName = ex.exerciseName, setNumber = count + 1, weight = weight, unit = ex.unit,
            reps = reps, rir = rir, sessionId = current.id, templateId = ex.id, muscle = ex.muscleGroup)
        dao.insertWorkoutSet(set)
        val (next, rest) = WorkoutRules.next(rows, current.cursor, prior + set)
        val until = if (rest && ex.restSeconds > 0) System.currentTimeMillis() + 1000L * ex.restSeconds else 0L
        dao.save(current.copy(cursor = next, restUntil = until))
        after = { timer(until, rows[next].exerciseName) }
    }

    fun undo(session: Session) = edit {
        val current = dao.activeNow() ?: return@edit
        if (current.id != session.id) return@edit
        val last = dao.sessionSets(current.id).maxByOrNull { it.id } ?: return@edit
        dao.deleteWorkoutSet(last)
        dao.save(current.copy(cursor = current.rows().indexOfFirst { it.id == last.templateId }.coerceAtLeast(0), restUntil = 0))
        after = { timer(0, "") }
    }

    fun setDeadline(until: Long) {
        scope.launch { db.withTransaction { dao.activeNow()?.let { dao.save(it.copy(restUntil = until)) } } }
    }

    fun finish(session: Session) = edit {
        val current = dao.activeNow() ?: return@edit
        if (current.id != session.id) return@edit
        val logged = dao.sessionSets(current.id)
        val end = System.currentTimeMillis().coerceAtLeast(current.started + 1000)
        if (logged.isEmpty()) dao.drop(current) else dao.save(current.copy(ended = end, restUntil = 0))
        after = { timer(0, "") }
        if (logged.isNotEmpty()) {
            val old = dao.historicalSets(current.id).groupBy { it.exerciseName }
            fun kg(set: WorkoutSetEntity) = if (set.unit == "kg") set.weight.toDouble() else set.weight / 2.20462
            val prs = logged.groupBy { it.exerciseName }.count { (name, sets) ->
                val best = old[name]?.maxOfOrNull { kg(it) }
                best != null && sets.maxOf { kg(it) } > best
            }
            val result = Recap(current.title, (end - current.started) / 1000, logged.size,
                logged.sumOf { it.reps }, logged.sumOf { kg(it) * it.reps }, prs)
            after = {
                timer(0, "")
                recap.value = result
                scope.launch {
                    val ok = runCatching { health.writeWorkoutSession("APEX FIT · " + current.title, current.started, end) }.getOrDefault(false)
                    if (!ok) notifyUser("Training lokal gespeichert · Health Connect wurde nicht aktualisiert")
                }
            }
        }
    }
}
